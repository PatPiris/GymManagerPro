package DAO;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Seguimiento diario automatico: arma la lista del dia a partir del plan de
 * entrenamiento y del plan nutricional ACTIVOS del alumno, y guarda los checks.
 * Convencion de dia: 1 = Lunes ... 7 = Domingo (igual que dia_semana en los planes).
 */
public class SeguimientoDiarioDAO {

    private static final Logger LOG = Logger.getLogger(SeguimientoDiarioDAO.class.getName());

    public static final String ENTRENAMIENTO = "ENTRENAMIENTO";
    public static final String NUTRICION     = "NUTRICION";

    // Tipos auxiliares

    /** Duracion de un plan desde su fecha de asignacion (despues de eso se considera vencido). */
    public static final int DURACION_PLAN_SEMANAS = 4;

    public static class PlanRef {
        public int id;
        public String nombre;
        public LocalDate desde;     // fecha de asignacion
        public LocalDate hasta;     // ultimo dia de vigencia
        public boolean vencido;     // la fecha consultada es posterior a "hasta"
    }

    public static class Item {
        public int idDetalle;
        public String titulo;
        public String detalle;
        public String extra;
        public boolean cumplido;
        public String marcadoPor;
        public String marcadoRol;
    }

    // PLAN VIGENTE PARA UNA FECHA

    /**
     * Plan activo mas reciente ASIGNADO hasta la fecha consultada. Devuelve null si todavia no habia
     * ningun plan asignado en esa fecha. Si lo hay pero ya paso su vigencia, viene con vencido = true.
     */
    public PlanRef planParaFecha(String tipo, int idAlumno, LocalDate fecha) throws SQLException {
        String sql = ENTRENAMIENTO.equals(tipo)
            ? "SELECT id_plan_entrenamiento AS id, nombre, fecha_asignacion FROM planes_entrenamiento "
              + "WHERE id_alumno = ? AND activo = true AND fecha_asignacion <= ? "
              + "ORDER BY fecha_asignacion DESC, id_plan_entrenamiento DESC LIMIT 1"
            : "SELECT id_plan_nutricional AS id, nombre, fecha_asignacion FROM planes_nutricionales "
              + "WHERE id_alumno = ? AND activo = true AND fecha_asignacion <= ? "
              + "ORDER BY fecha_asignacion DESC, id_plan_nutricional DESC LIMIT 1";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idAlumno);
            ps.setDate(2, Date.valueOf(fecha));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    PlanRef p = new PlanRef();
                    p.id = rs.getInt("id");
                    p.nombre = rs.getString("nombre");
                    p.desde = rs.getDate("fecha_asignacion").toLocalDate();
                    p.hasta = p.desde.plusWeeks(DURACION_PLAN_SEMANAS).minusDays(1);
                    p.vencido = fecha.isAfter(p.hasta);
                    return p;
                }
            }
        }
        return null;
    }

    /** Fecha en que empieza el primer plan activo del alumno (null si no tiene ninguno). */
    public LocalDate inicioPrimerPlan(String tipo, int idAlumno) throws SQLException {
        String sql = ENTRENAMIENTO.equals(tipo)
            ? "SELECT MIN(fecha_asignacion) FROM planes_entrenamiento WHERE id_alumno = ? AND activo = true"
            : "SELECT MIN(fecha_asignacion) FROM planes_nutricionales WHERE id_alumno = ? AND activo = true";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idAlumno);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getDate(1) != null) return rs.getDate(1).toLocalDate();
            }
        }
        return null;
    }

    // LISTA DEL DIA

    public List<Item> itemsDelDia(String tipo, int idPlan, int idAlumno, int diaSemana, LocalDate fecha) throws SQLException {
        List<Item> lista = new ArrayList<>();
        String sql;
        if (ENTRENAMIENTO.equals(tipo)) {
            sql = "SELECT d.id_detalle, COALESCE(e.nombre, 'Ejercicio #' || d.id_ejercicio) AS titulo, d.series, d.repeticiones, "
                + "d.peso_sugerido, d.descanso_segundos, "
                + "s.cumplido, s.marcado_por, s.marcado_rol "
                + "FROM detalle_plan_entrenamiento d "
                + "LEFT JOIN ejercicios e ON e.id_ejercicio = d.id_ejercicio "
                + "LEFT JOIN seguimiento_diario s ON s.tipo = 'ENTRENAMIENTO' "
                + "     AND s.id_detalle = d.id_detalle AND s.fecha = ? "
                + "WHERE d.id_plan_entrenamiento = ? AND d.dia_semana = ? "
                + "ORDER BY d.orden_ejecucion, d.id_detalle";
        } else {
            sql = "SELECT d.id_detalle, d.comida::text AS titulo, d.descripcion, d.tipo_dia, "
                + "d.calorias_parcial, "
                + "s.cumplido, s.marcado_por, s.marcado_rol "
                + "FROM detalle_plan_nutricional d "
                + "LEFT JOIN seguimiento_diario s ON s.tipo = 'NUTRICION' "
                + "     AND s.id_detalle = d.id_detalle AND s.fecha = ? "
                + "WHERE d.id_plan_nutricional = ? AND (d.dia_semana = ? OR d.dia_semana IS NULL) "
                + "ORDER BY d.orden_comida, d.id_detalle";
        }
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(fecha));
            ps.setInt(2, idPlan);
            ps.setInt(3, diaSemana);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Item it = new Item();
                    it.idDetalle  = rs.getInt("id_detalle");
                    it.titulo     = rs.getString("titulo");
                    it.cumplido   = rs.getBoolean("cumplido") && !rs.wasNull();
                    it.marcadoPor = rs.getString("marcado_por");
                    it.marcadoRol = rs.getString("marcado_rol");
                    if (ENTRENAMIENTO.equals(tipo)) {
                        StringBuilder sb = new StringBuilder();
                        sb.append(rs.getInt("series")).append(" series x ").append(rs.getInt("repeticiones")).append(" reps");
                        BigDecimal peso = rs.getBigDecimal("peso_sugerido");
                        if (peso != null && peso.signum() > 0) sb.append(" · ").append(peso.stripTrailingZeros().toPlainString()).append(" kg");
                        int descanso = rs.getInt("descanso_segundos");
                        if (descanso > 0) sb.append(" · descanso ").append(descanso).append(" s");
                        it.detalle = sb.toString();
                        it.extra = "";
                    } else {
                        String desc = rs.getString("descripcion");
                        it.detalle = (desc != null && !desc.trim().isEmpty()) ? desc : "(ver detalle en el plan nutricional)";
                        it.extra = rs.getString("tipo_dia") != null ? rs.getString("tipo_dia") : "";
                    }
                    lista.add(it);
                }
            }
        }
        return lista;
    }

    // RESUMEN SEMANAL

    /** Cantidad de items planificados por dia de la semana (clave 0 = items sin dia, se repiten a diario). */
    public Map<Integer, Integer> planificadosPorDia(String tipo, int idPlan) throws SQLException {
        Map<Integer, Integer> mapa = new HashMap<>();
        String sql = ENTRENAMIENTO.equals(tipo)
            ? "SELECT dia_semana, COUNT(*) AS n FROM detalle_plan_entrenamiento WHERE id_plan_entrenamiento = ? GROUP BY dia_semana"
            : "SELECT dia_semana, COUNT(*) AS n FROM detalle_plan_nutricional WHERE id_plan_nutricional = ? GROUP BY dia_semana";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idPlan);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int dia = rs.getInt("dia_semana");
                    if (rs.wasNull()) dia = 0;
                    mapa.merge(dia, rs.getInt("n"), Integer::sum);
                }
            }
        }
        return mapa;
    }

    /** Cuenta solo marcas que pertenecen a items del plan indicado (ignora marcas de planes eliminados o anteriores). */
    public int contarCumplidos(String tipo, int idAlumno, int idPlan, LocalDate desde, LocalDate hasta) throws SQLException {
        String existe = ENTRENAMIENTO.equals(tipo)
            ? "EXISTS (SELECT 1 FROM detalle_plan_entrenamiento d WHERE d.id_detalle = s.id_detalle AND d.id_plan_entrenamiento = ?)"
            : "EXISTS (SELECT 1 FROM detalle_plan_nutricional d WHERE d.id_detalle = s.id_detalle AND d.id_plan_nutricional = ?)";
        String sql = "SELECT COUNT(*) FROM seguimiento_diario s "
                   + "WHERE s.id_alumno = ? AND s.tipo = ? AND s.cumplido = true AND s.fecha BETWEEN ? AND ? AND " + existe;
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idAlumno);
            ps.setString(2, tipo);
            ps.setDate(3, Date.valueOf(desde));
            ps.setDate(4, Date.valueOf(hasta));
            ps.setInt(5, idPlan);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        return 0;
    }

    // VALIDAR QUE EL ITEM PERTENEZCA AL ALUMNO Y AL DIA

    public boolean itemValido(String tipo, int idDetalle, int idAlumno, int diaSemana, int idPlan) {
        String sql = ENTRENAMIENTO.equals(tipo)
            ? "SELECT 1 FROM detalle_plan_entrenamiento d "
              + "JOIN planes_entrenamiento p ON p.id_plan_entrenamiento = d.id_plan_entrenamiento "
              + "WHERE d.id_detalle = ? AND p.id_alumno = ? AND d.dia_semana = ? AND p.id_plan_entrenamiento = ?"
            : "SELECT 1 FROM detalle_plan_nutricional d "
              + "JOIN planes_nutricionales p ON p.id_plan_nutricional = d.id_plan_nutricional "
              + "WHERE d.id_detalle = ? AND p.id_alumno = ? AND (d.dia_semana = ? OR d.dia_semana IS NULL) "
              + "AND p.id_plan_nutricional = ?";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idDetalle);
            ps.setInt(2, idAlumno);
            ps.setInt(3, diaSemana);
            ps.setInt(4, idPlan);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error validando item de seguimiento", e);
            return false;
        }
    }

    // MARCAR / DESMARCAR

    public boolean marcar(String tipo, int idDetalle, int idAlumno, LocalDate fecha,
                          boolean cumplido, String usuario, String rol) {
        String sql = "INSERT INTO seguimiento_diario "
                   + "(id_alumno, tipo, id_detalle, fecha, cumplido, marcado_por, marcado_rol, fecha_marcado) "
                   + "VALUES (?,?,?,?,?,?,?, NOW()) "
                   + "ON CONFLICT (tipo, id_detalle, fecha) DO UPDATE SET "
                   + "cumplido = EXCLUDED.cumplido, marcado_por = EXCLUDED.marcado_por, "
                   + "marcado_rol = EXCLUDED.marcado_rol, fecha_marcado = NOW()";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idAlumno);
            ps.setString(2, tipo);
            ps.setInt(3, idDetalle);
            ps.setDate(4, Date.valueOf(fecha));
            ps.setBoolean(5, cumplido);
            ps.setString(6, usuario);
            ps.setString(7, rol);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error marcando seguimiento (" + tipo + " detalle " + idDetalle + ")", e);
            return false;
        }
    }
}
