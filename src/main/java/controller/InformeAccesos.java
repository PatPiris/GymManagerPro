package controller;

import controller.InformeBuilder.Col;
import controller.InformeBuilder.ErrorInforme;
import controller.InformeBuilder.Plantilla;
import controller.InformeBuilder.Resultado;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Informes de ACCESOS de alumnos al sistema (login con QR),
 *   - cuantas personas ingresaron al sistema
 *   - en que horario (o dia de la semana) hay mas movimiento
 *
 * Lee la tabla log_accesos_alumno (la llena LoginQRServlet en cada ingreso).
 * Clase auxiliar, NO es un servlet. Genera el mismo tipo de PDF que los informes
 * personalizados (JRXML dinamico + filas ya formateadas), asi que el diseno, el logo
 * y el "Generado por" son iguales al resto.
 *
 * Parametros (en el mapa p): modo = resumido | detallado, agrupar = hora | dia
 * (solo resumido), desde, hasta (opcionales, yyyy-MM-dd) y alumno (id, opcional).
 */
public class InformeAccesos {

    public static final int MAX_FILAS = 5000;
    private static final String[] DIAS = {"", "Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo"};

    public static Resultado construir(Connection con, Map<String, String> p, String generadoPor, String rutaLogo)
            throws SQLException, ErrorInforme {

        boolean resumido = !"detallado".equals(p.get("modo"));
        boolean porDia = "dia".equals(p.get("agrupar"));

        Date desde = parseFecha(p.get("desde"));
        Date hasta = parseFecha(p.get("hasta"));
        if (desde != null && hasta != null && desde.after(hasta)) {
            throw new ErrorInforme("La fecha 'Desde' no puede ser posterior a 'Hasta'");
        }

        List<String> textos = new ArrayList<>();
        StringBuilder where = new StringBuilder(" WHERE 1 = 1");
        int idAlumno = 0;
        String a = p.get("alumno");
        if (a != null && a.matches("\\d{1,9}")) idAlumno = Integer.parseInt(a);
        if (idAlumno > 0) {
            where.append(" AND l.id_alumno = ?");
            textos.add("Alumno: " + nombreAlumno(con, idAlumno));
        }
        if (desde != null) where.append(" AND l.fecha_hora::date >= ?");
        if (hasta != null) where.append(" AND l.fecha_hora::date <= ?");

        Resultado r = new Resultado();
        if (resumido) resumen(con, where.toString(), idAlumno, desde, hasta, porDia, r);
        else detalle(con, where.toString(), idAlumno, desde, hasta, r);

        r.parametros.put("TITULO", "Informe " + (resumido ? "Resumido" : "Detallado") + " de Accesos de Alumnos");
        r.parametros.put("PERIODO", periodo(desde, hasta));
        if (resumido) textos.add(porDia ? "Análisis por día de la semana" : "Análisis por franja horaria");
        r.parametros.put("FILTROS_TXT", textos.isEmpty() ? "Sin filtros adicionales" : String.join("  ·  ", textos));
        r.parametros.put("GENERADO_POR", generadoPor);
        r.parametros.put("LOGO", rutaLogo == null ? "" : rutaLogo);

        String sufijo = (desde != null ? fmt2(desde) : "inicio") + "_a_" + (hasta != null ? fmt2(hasta) : "hoy");
        r.nombreArchivo = "informe_accesos_" + (resumido ? (porDia ? "por_dia_" : "por_hora_") : "detallado_") + sufijo + ".pdf";
        return r;
    }

    // Resumido: ingresos por franja horaria o por dia de la semana

    private static void resumen(Connection con, String where, int idAlumno, Date desde, Date hasta,
                                boolean porDia, Resultado r) throws SQLException {
        String clave = porDia ? "EXTRACT(ISODOW FROM l.fecha_hora)::int" : "EXTRACT(HOUR FROM l.fecha_hora)::int";
        String sql = "SELECT " + clave + " AS k, COUNT(*) AS n, COUNT(DISTINCT l.id_alumno) AS d "
                   + "FROM log_accesos_alumno l" + where + " GROUP BY 1 ORDER BY 1";

        List<int[]> datos = new ArrayList<>();
        long total = 0;
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            asignar(ps, idAlumno, desde, hasta);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int[] f = {rs.getInt("k"), rs.getInt("n"), rs.getInt("d")};
                    datos.add(f);
                    total += f[1];
                }
            }
        }

        long distintos = 0;
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT COUNT(DISTINCT l.id_alumno) FROM log_accesos_alumno l" + where)) {
            asignar(ps, idAlumno, desde, hasta);
            try (ResultSet rs = ps.executeQuery()) { if (rs.next()) distintos = rs.getLong(1); }
        }

        int[] pico = null;
        for (int[] f : datos) if (pico == null || f[1] > pico[1]) pico = f;

        for (int[] f : datos) {
            Map<String, Object> fila = new HashMap<>();
            String etiqueta = porDia ? DIAS[Math.max(1, Math.min(7, f[0]))] : String.format("%02d:00 a %02d:59", f[0], f[0]);
            if (pico != null && f == pico) etiqueta += "   (pico)";
            fila.put("c0", etiqueta);
            fila.put("c1", String.valueOf(f[1]));
            fila.put("c2", total > 0 ? String.format("%.1f %%", f[1] * 100.0 / total).replace('.', ',') : "-");
            fila.put("c3", String.valueOf(f[2]));
            r.filas.add(fila);
        }
        r.registros = datos.size();

        List<Col> cols = new ArrayList<>();
        cols.add(col(porDia ? "Día de la semana" : "Franja horaria", "Left", 2.0, null));
        cols.add(col("Ingresos", "Center", 1.0, String.valueOf(total)));
        cols.add(col("% del total", "Center", 1.0, null));
        cols.add(col("Alumnos distintos", "Center", 1.2, null));
        r.jrxml = Plantilla.generar(cols, r.parametros);

        StringBuilder t = new StringBuilder("Total de ingresos: " + total + "  ·  Alumnos distintos: " + distintos);
        if (pico != null) {
            t.append("  ·  ").append(porDia ? "Día con más ingresos: " : "Horario con más ingresos: ")
             .append(porDia ? DIAS[Math.max(1, Math.min(7, pico[0]))] : String.format("%02d:00 a %02d:59", pico[0], pico[0]))
             .append(" (").append(pico[1]).append(")");
        }
        r.parametros.put("TOTAL_TXT", t.toString());
    }

    // Detallado: un renglon por ingreso

    private static void detalle(Connection con, String where, int idAlumno, Date desde, Date hasta, Resultado r)
            throws SQLException, ErrorInforme {
        String sql = "SELECT l.id_log, a.nombre || ' ' || a.apellido AS alumno, a.documento, l.fecha_hora, l.metodo_ingreso "
                   + "FROM log_accesos_alumno l JOIN alumnos a ON a.id_alumno = l.id_alumno" + where
                   + " ORDER BY l.fecha_hora DESC, l.id_log DESC LIMIT " + (MAX_FILAS + 1);

        SimpleDateFormat sf = new SimpleDateFormat("dd/MM/yyyy");
        SimpleDateFormat sh = new SimpleDateFormat("HH:mm");
        java.util.Set<String> alumnos = new java.util.HashSet<>();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            asignar(ps, idAlumno, desde, hasta);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    if (r.registros >= MAX_FILAS) throw new ErrorInforme(
                            "El informe supera " + MAX_FILAS + " filas. Acotá el período o elegí un alumno.");
                    Timestamp ts = rs.getTimestamp("fecha_hora");
                    Map<String, Object> fila = new HashMap<>();
                    fila.put("c0", String.valueOf(rs.getInt("id_log")));
                    fila.put("c1", nz(rs.getString("alumno")));
                    fila.put("c2", nz(rs.getString("documento")));
                    fila.put("c3", ts == null ? "-" : sf.format(ts));
                    fila.put("c4", ts == null ? "-" : sh.format(ts));
                    fila.put("c5", nz(rs.getString("metodo_ingreso")));
                    alumnos.add(fila.get("c1") + "|" + fila.get("c2"));
                    r.filas.add(fila);
                    r.registros++;
                }
            }
        }

        List<Col> cols = new ArrayList<>();
        cols.add(col("N°", "Center", 0.6, null));
        cols.add(col("Alumno", "Left", 2.4, null));
        cols.add(col("Documento", "Center", 1.2, null));
        cols.add(col("Fecha", "Center", 1.1, null));
        cols.add(col("Hora", "Center", 0.8, null));
        cols.add(col("Método", "Center", 0.9, null));
        r.jrxml = Plantilla.generar(cols, r.parametros);
        r.parametros.put("TOTAL_TXT", "Total de ingresos: " + r.registros + "  ·  Alumnos distintos: " + alumnos.size());
    }

    // Utilidades

    private static Col col(String label, String align, double peso, String total) {
        Col c = new Col();
        c.label = label;
        c.align = align;
        c.peso = peso;
        c.total = total;
        return c;
    }

    private static void asignar(PreparedStatement ps, int idAlumno, Date desde, Date hasta) throws SQLException {
        int i = 1;
        if (idAlumno > 0) ps.setInt(i++, idAlumno);
        if (desde != null) ps.setDate(i++, desde);
        if (hasta != null) ps.setDate(i, hasta);
    }

    private static String nombreAlumno(Connection con, int id) {
        try (PreparedStatement ps = con.prepareStatement("SELECT nombre || ' ' || apellido FROM alumnos WHERE id_alumno = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) { if (rs.next()) return rs.getString(1); }
        } catch (SQLException ignorada) { /* se muestra el id */ }
        return "#" + id;
    }

    private static Date parseFecha(String s) throws ErrorInforme {
        if (s == null || s.trim().isEmpty()) return null;
        try { return Date.valueOf(s.trim()); }
        catch (IllegalArgumentException e) { throw new ErrorInforme("Fecha inválida: " + s + " (use yyyy-MM-dd)"); }
    }

    private static String periodo(Date desde, Date hasta) {
        SimpleDateFormat f = new SimpleDateFormat("dd/MM/yyyy");
        if (desde != null && hasta != null) return "Del " + f.format(desde) + " al " + f.format(hasta);
        if (desde != null) return "Desde el " + f.format(desde);
        if (hasta != null) return "Hasta el " + f.format(hasta);
        return "Todas las fechas";
    }

    private static String fmt2(Date d) { return new SimpleDateFormat("yyyy-MM-dd").format(d); }
    private static String nz(String v) { return v == null ? "" : v; }
}
