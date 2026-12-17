package DAO;

import modelo.PlanEntrenamientoModelo;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class PlanEntrenamientoDAO {

    private static final Logger LOG = Logger.getLogger(PlanEntrenamientoDAO.class.getName());

    // GUARDAR

    public boolean guardar(PlanEntrenamientoModelo p) {
        try (Connection con = Conexion.getConnection()) {
            return guardar(con, p);
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error guardando plan entrenamiento", e);
            return false;
        }
    }

    public boolean guardar(Connection con, PlanEntrenamientoModelo p) throws SQLException {
        String sql = "INSERT INTO planes_entrenamiento "
                   + "(id_alumno, nombre, objetivo, nivel, fecha_creacion, fecha_asignacion, "
                   + "activo, generado_por_ia, observaciones) "
                   + "VALUES (?, ?, ?::objetivo_tipo, ?::nivel_tipo, ?, ?, ?, ?, ?)";

        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, p.getIdAlumno());
            ps.setString(2, p.getNombre());
            ps.setString(3, p.getObjetivo());
            ps.setString(4, p.getNivel());
            ps.setDate(5, p.getFechaCreacion()   != null ? p.getFechaCreacion()   : new Date(System.currentTimeMillis()));
            ps.setDate(6, p.getFechaAsignacion() != null ? p.getFechaAsignacion() : new Date(System.currentTimeMillis()));
            ps.setBoolean(7, p.isActivo());
            ps.setBoolean(8, p.isGeneradoPorIa());
            ps.setString(9, p.getObservaciones());

            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) p.setIdPlanEntrenamiento(rs.getInt(1));
                }
                return true;
            }
        }
        return false;
    }

    // ACTUALIZAR

    public boolean actualizar(PlanEntrenamientoModelo p) {
        try (Connection con = Conexion.getConnection()) {
            return actualizar(con, p);
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error actualizando plan entrenamiento ID: " + p.getIdPlanEntrenamiento(), e);
            return false;
        }
    }

    public boolean actualizar(Connection con, PlanEntrenamientoModelo p) throws SQLException {
        String sql = "UPDATE planes_entrenamiento SET "
                   + "id_alumno=?, nombre=?, objetivo=?::objetivo_tipo, nivel=?::nivel_tipo, "
                   + "fecha_asignacion=?, activo=?, observaciones=? "
                   + "WHERE id_plan_entrenamiento=?";

        try (PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, p.getIdAlumno());
            ps.setString(2, p.getNombre());
            ps.setString(3, p.getObjetivo());
            ps.setString(4, p.getNivel());
            ps.setDate(5, p.getFechaAsignacion() != null ? p.getFechaAsignacion() : new Date(System.currentTimeMillis()));
            ps.setBoolean(6, p.isActivo());
            ps.setString(7, p.getObservaciones());
            ps.setInt(8, p.getIdPlanEntrenamiento());

            return ps.executeUpdate() > 0;
        }
    }

    // LISTAR TODOS

    public List<PlanEntrenamientoModelo> listar() {
        return listarConFiltro(false);
    }

    // LISTAR ACTIVOS

    public List<PlanEntrenamientoModelo> listarActivos() {
        return listarConFiltro(true);
    }

    /**
     * Trae los planes con el nombre del alumno vía JOIN en una sola consulta,
     * en vez de hacer un findById() por cada plan (evita el problema N+1).
     * El nombre/apellido se guardan en nombreAlumnoJoin/apellidoAlumnoJoin,
     * campos de conveniencia que no se persisten en la tabla planes_entrenamiento.
     */
    private List<PlanEntrenamientoModelo> listarConFiltro(boolean soloActivos) {
        List<PlanEntrenamientoModelo> lista = new ArrayList<>();
        String sql = soloActivos
                ? "SELECT pe.*, a.nombre AS nombre_alumno_join, a.apellido AS apellido_alumno_join "
                  + "FROM planes_entrenamiento pe JOIN alumnos a ON a.id_alumno = pe.id_alumno "
                  + "WHERE pe.activo = true ORDER BY pe.fecha_creacion DESC"
                : "SELECT pe.*, a.nombre AS nombre_alumno_join, a.apellido AS apellido_alumno_join "
                  + "FROM planes_entrenamiento pe JOIN alumnos a ON a.id_alumno = pe.id_alumno "
                  + "ORDER BY pe.fecha_creacion DESC";

        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                PlanEntrenamientoModelo p = mapear(rs);
                p.setNombreAlumnoJoin(rs.getString("nombre_alumno_join"));
                p.setApellidoAlumnoJoin(rs.getString("apellido_alumno_join"));
                lista.add(p);
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error listando planes entrenamiento", e);
        }
        return lista;
    }

    // LISTAR POR ALUMNO

    public List<PlanEntrenamientoModelo> listarPorAlumno(int idAlumno) {
        List<PlanEntrenamientoModelo> lista = new ArrayList<>();
        String sql = "SELECT * FROM planes_entrenamiento WHERE id_alumno = ? ORDER BY fecha_creacion DESC";

        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idAlumno);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error listando planes alumno ID: " + idAlumno, e);
        }
        return lista;
    }

    // FIND BY ID

    public PlanEntrenamientoModelo findById(int id) {
        String sql = "SELECT * FROM planes_entrenamiento WHERE id_plan_entrenamiento = ?";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error buscando plan entrenamiento ID: " + id, e);
        }
        return null;
    }

    // ELIMINAR (baja lógica)

    public boolean eliminar(int id) {
        String sql = "UPDATE planes_entrenamiento SET activo = false WHERE id_plan_entrenamiento = ?";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error eliminando plan entrenamiento ID: " + id, e);
            return false;
        }
    }

    // MAPPER

    private PlanEntrenamientoModelo mapear(ResultSet rs) throws SQLException {
        PlanEntrenamientoModelo p = new PlanEntrenamientoModelo();
        p.setIdPlanEntrenamiento(rs.getInt("id_plan_entrenamiento"));
        p.setIdAlumno(rs.getInt("id_alumno"));
        p.setNombre(rs.getString("nombre"));
        p.setObjetivo(rs.getString("objetivo"));
        p.setNivel(rs.getString("nivel"));
        p.setFechaCreacion(rs.getDate("fecha_creacion"));
        p.setFechaAsignacion(rs.getDate("fecha_asignacion"));
        p.setActivo(rs.getBoolean("activo"));
        p.setGeneradoPorIa(rs.getBoolean("generado_por_ia"));
        p.setObservaciones(rs.getString("observaciones"));
        return p;
    }
}
