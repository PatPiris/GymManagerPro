package controller;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Calcula, para cada alumno ACTIVO, cuando vence su proxima cuota y en que situacion esta.
 * Clase auxiliar (no es un servlet): la usa PagoServlet en la accion "vencimientos".
 *
 * Regla: el vencimiento mensual cae el mismo dia del mes en que el alumno ingreso
 * (si el mes no tiene ese dia, el ultimo dia del mes). Se toma el ULTIMO pago del alumno
 * (el de mayor fecha de vencimiento):
 *   - Si NO esta pagado, el proximo vencimiento es el de ese pago.
 *   - Si esta PAGADO, el proximo vencimiento es el siguiente dia de ingreso posterior al suyo.
 *   - Sin pagos, el proximo vencimiento es la proxima vez que llega el dia de su ingreso.
 *
 * Situacion: VENCIDO (fecha pasada), POR_VENCER (hasta N dias, parametro dias_aviso_vencimiento; 7 por defecto), PENDIENTE (cuota generada,
 * falta mas de 7 dias), AL_DIA (pagado y falta mas de 7 dias), SIN_CUOTAS (nunca se registro un pago).
 */
public class VencimientosCuotas {

    public static final int DIAS_POR_VENCER = 7;
    private static final ZoneId ZONA = ZoneId.of("America/Asuncion");

    private static class Fila {
        int idAlumno;
        String nombre, documento, descripcion, estadoUltimo, situacion;
        LocalDate ingreso, ultimoVenc, proximo;
        Integer idPago;
        String monto;
        long dias;
    }

    public static String[] SITUACIONES = {"VENCIDO", "POR_VENCER", "PENDIENTE", "SIN_CUOTAS", "AL_DIA"};

    public static JsonObject listar(Connection con) throws SQLException {
        return listar(con, LocalDate.now(ZONA));
    }

    /** Version con fecha "hoy" explicita (para pruebas). */
    public static JsonObject listar(Connection con, LocalDate hoy) throws SQLException {
        final int diasAviso = diasAviso(con);   // parametro "dias_aviso_vencimiento" (RF-019)
        String sql = "SELECT a.id_alumno, a.nombre, a.apellido, a.documento, a.fecha_ingreso, "
                   + "       u.id_pago, u.descripcion, u.monto, u.fecha_vencimiento, u.estado "
                   + "FROM alumnos a "
                   + "LEFT JOIN LATERAL ( "
                   + "    SELECT p.id_pago, p.descripcion, p.monto, p.fecha_vencimiento, p.estado "
                   + "    FROM pagos p "
                   + "    WHERE p.id_alumno = a.id_alumno AND p.fecha_vencimiento IS NOT NULL "
                   + "    ORDER BY p.fecha_vencimiento DESC, p.id_pago DESC LIMIT 1 "
                   + ") u ON TRUE "
                   + "WHERE a.activo = true "
                   + "ORDER BY a.apellido, a.nombre";

        List<Fila> filas = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Fila f = new Fila();
                f.idAlumno = rs.getInt("id_alumno");
                f.nombre = (nz(rs.getString("nombre")) + " " + nz(rs.getString("apellido"))).trim();
                f.documento = nz(rs.getString("documento"));
                Date ing = rs.getDate("fecha_ingreso");
                f.ingreso = ing == null ? null : ing.toLocalDate();
                int idPago = rs.getInt("id_pago");
                if (!rs.wasNull()) {
                    f.idPago = idPago;
                    f.descripcion = nz(rs.getString("descripcion"));
                    f.monto = rs.getBigDecimal("monto") == null ? "0" : rs.getBigDecimal("monto").toPlainString();
                    Date v = rs.getDate("fecha_vencimiento");
                    f.ultimoVenc = v == null ? null : v.toLocalDate();
                    f.estadoUltimo = nz(rs.getString("estado"));
                }
                calcular(f, hoy, diasAviso);
                filas.add(f);
            }
        }

        // Orden: lo mas urgente primero
        filas.sort(Comparator
                .comparingInt((Fila f) -> indice(f.situacion))
                .thenComparing((Fila f) -> f.proximo));

        int[] cont = new int[SITUACIONES.length];
        JsonArray arr = new JsonArray();
        for (Fila f : filas) {
            cont[indice(f.situacion)]++;
            JsonObject o = new JsonObject();
            o.addProperty("idAlumno", f.idAlumno);
            o.addProperty("alumno", f.nombre);
            o.addProperty("documento", f.documento);
            o.addProperty("fechaIngreso", f.ingreso == null ? "" : f.ingreso.toString());
            o.addProperty("proximoVencimiento", f.proximo.toString());
            o.addProperty("dias", f.dias);
            o.addProperty("situacion", f.situacion);
            if (f.idPago != null) {
                o.addProperty("idUltimoPago", f.idPago);
                o.addProperty("ultimaDescripcion", f.descripcion);
                o.addProperty("ultimoMonto", f.monto);
                o.addProperty("ultimoVencimiento", f.ultimoVenc == null ? "" : f.ultimoVenc.toString());
                o.addProperty("ultimoEstado", f.estadoUltimo);
            }
            arr.add(o);
        }

        JsonObject res = new JsonObject();
        res.add("alumnos", arr);
        JsonObject resumen = new JsonObject();
        for (int i = 0; i < SITUACIONES.length; i++) resumen.addProperty(SITUACIONES[i], cont[i]);
        resumen.addProperty("total", filas.size());
        res.add("resumen", resumen);
        res.addProperty("hoy", hoy.toString());
        return res;
    }

    // Regla de calculo

    private static void calcular(Fila f, LocalDate hoy, int diasAviso) {
        int dia = f.ingreso != null ? f.ingreso.getDayOfMonth() : 10;   // sin ingreso: dia 10

        if (f.idPago == null || f.ultimoVenc == null) {
            LocalDate candidato = conDia(YearMonth.from(hoy), dia);
            if (candidato.isBefore(hoy)) candidato = conDia(YearMonth.from(hoy).plusMonths(1), dia);
            f.proximo = candidato;
            f.situacion = "SIN_CUOTAS";
        } else if (!"PAGADO".equalsIgnoreCase(f.estadoUltimo)) {
            f.proximo = f.ultimoVenc;
            long d = ChronoUnit.DAYS.between(hoy, f.proximo);
            f.situacion = d < 0 ? "VENCIDO" : (d <= diasAviso ? "POR_VENCER" : "PENDIENTE");
        } else {
            // primer dia de "ingreso" posterior al ultimo vencimiento pagado
            LocalDate cand = conDia(YearMonth.from(f.ultimoVenc), dia);
            if (!cand.isAfter(f.ultimoVenc)) cand = conDia(YearMonth.from(f.ultimoVenc).plusMonths(1), dia);
            f.proximo = cand;
            long d = ChronoUnit.DAYS.between(hoy, f.proximo);
            f.situacion = d < 0 ? "VENCIDO" : (d <= diasAviso ? "POR_VENCER" : "AL_DIA");
        }
        f.dias = ChronoUnit.DAYS.between(hoy, f.proximo);   // negativo = dias de atraso
    }

    /** Dias de aviso configurados en parametros_generales; si no existe o es invalido, 7. */
    private static int diasAviso(Connection con) {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT valor FROM parametros_generales WHERE clave = 'dias_aviso_vencimiento'");
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                int n = Integer.parseInt(rs.getString(1).trim());
                if (n >= 1 && n <= 30) return n;
            }
        } catch (Exception e) {
            // tabla inexistente o valor invalido: se usa el valor por defecto
        }
        return DIAS_POR_VENCER;
    }

    private static LocalDate conDia(YearMonth ym, int dia) {
        return ym.atDay(Math.min(dia, ym.lengthOfMonth()));
    }

    private static int indice(String situacion) {
        for (int i = 0; i < SITUACIONES.length; i++) if (SITUACIONES[i].equals(situacion)) return i;
        return SITUACIONES.length - 1;
    }

    private static String nz(String v) { return v == null ? "" : v; }
}
