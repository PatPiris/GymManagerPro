package DAO;

import modelo.PlanNutricionalModelo;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;

public class PlanNutricionalDAO {

    private static final Logger LOG = Logger.getLogger(PlanNutricionalDAO.class.getName());

    // GUARDAR

    public boolean guardar(PlanNutricionalModelo p) {
        try (Connection con = Conexion.getConnection()) {
            return guardar(con, p);
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error guardando plan nutricional", e);
            return false;
        }
    }

    public boolean guardar(Connection con, PlanNutricionalModelo p) throws SQLException {
        String sql = "INSERT INTO planes_nutricionales "
                   + "(id_alumno, nombre, objetivo, calorias_diarias, proteinas_diarias, "
                   + "carbos_diarios, grasas_diarias, fecha_creacion, fecha_asignacion, "
                   + "activo, generado_por_ia, observaciones) "
                   + "VALUES (?, ?, ?::objetivo_tipo, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, p.getIdAlumno());
            ps.setString(2, p.getNombre());
            ps.setString(3, p.getObjetivo());
            ps.setBigDecimal(4, p.getCaloriasDiarias());
            ps.setBigDecimal(5, p.getProteinasDiarias());
            ps.setBigDecimal(6, p.getCarbosDiarios());
            ps.setBigDecimal(7, p.getGrasasDiarias());
            ps.setDate(8, p.getFechaCreacion()   != null ? p.getFechaCreacion()   : new Date(System.currentTimeMillis()));
            ps.setDate(9, p.getFechaAsignacion() != null ? p.getFechaAsignacion() : new Date(System.currentTimeMillis()));
            ps.setBoolean(10, p.isActivo());
            ps.setBoolean(11, p.isGeneradoPorIa());
            ps.setString(12, p.getObservaciones());

            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) p.setIdPlanNutricional(rs.getInt(1));
                }
                return true;
            }
        }
        return false;
    }

    // ACTUALIZAR

    public boolean actualizar(PlanNutricionalModelo p) {
        try (Connection con = Conexion.getConnection()) {
            return actualizar(con, p);
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error actualizando plan nutricional ID: " + p.getIdPlanNutricional(), e);
            return false;
        }
    }

    public boolean actualizar(Connection con, PlanNutricionalModelo p) throws SQLException {
        String sql = "UPDATE planes_nutricionales SET "
                   + "id_alumno=?, nombre=?, objetivo=?::objetivo_tipo, calorias_diarias=?, "
                   + "proteinas_diarias=?, carbos_diarios=?, grasas_diarias=?, "
                   + "fecha_asignacion=?, activo=?, observaciones=? "
                   + "WHERE id_plan_nutricional=?";

        try (PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, p.getIdAlumno());
            ps.setString(2, p.getNombre());
            ps.setString(3, p.getObjetivo());
            ps.setBigDecimal(4, p.getCaloriasDiarias());
            ps.setBigDecimal(5, p.getProteinasDiarias());
            ps.setBigDecimal(6, p.getCarbosDiarios());
            ps.setBigDecimal(7, p.getGrasasDiarias());
            ps.setDate(8, p.getFechaAsignacion() != null ? p.getFechaAsignacion() : new Date(System.currentTimeMillis()));
            ps.setBoolean(9, p.isActivo());
            ps.setString(10, p.getObservaciones());
            ps.setInt(11, p.getIdPlanNutricional());

            return ps.executeUpdate() > 0;
        }
    }

    // LISTAR TODOS

    public List<PlanNutricionalModelo> listar() {
        return listarConFiltro(false);
    }

    // LISTAR ACTIVOS

    public List<PlanNutricionalModelo> listarActivos() {
        return listarConFiltro(true);
    }

    private List<PlanNutricionalModelo> listarConFiltro(boolean soloActivos) {
        List<PlanNutricionalModelo> lista = new ArrayList<>();
        String sql = soloActivos
                ? "SELECT * FROM planes_nutricionales WHERE activo = true ORDER BY fecha_creacion DESC"
                : "SELECT * FROM planes_nutricionales ORDER BY fecha_creacion DESC";

        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(mapear(rs));
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error listando planes nutricionales", e);
        }
        return lista;
    }

    // LISTAR POR ALUMNO

    public List<PlanNutricionalModelo> listarPorAlumno(int idAlumno) {
        List<PlanNutricionalModelo> lista = new ArrayList<>();
        String sql = "SELECT * FROM planes_nutricionales WHERE id_alumno = ? ORDER BY fecha_creacion DESC";

        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idAlumno);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error listando planes nutricionales alumno ID: " + idAlumno, e);
        }
        return lista;
    }

    // FIND BY ID

    public PlanNutricionalModelo findById(int id) {
        String sql = "SELECT * FROM planes_nutricionales WHERE id_plan_nutricional = ?";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error buscando plan nutricional ID: " + id, e);
        }
        return null;
    }

    // ELIMINAR (baja lógica)

    public boolean eliminar(int id) {
        String sql = "UPDATE planes_nutricionales SET activo = false WHERE id_plan_nutricional = ?";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error eliminando plan nutricional ID: " + id, e);
            return false;
        }
    }

    // MAPPER

    private PlanNutricionalModelo mapear(ResultSet rs) throws SQLException {
        PlanNutricionalModelo p = new PlanNutricionalModelo();
        p.setIdPlanNutricional(rs.getInt("id_plan_nutricional"));
        p.setIdAlumno(rs.getInt("id_alumno"));
        p.setNombre(rs.getString("nombre"));
        p.setObjetivo(rs.getString("objetivo"));
        p.setCaloriasDiarias(rs.getBigDecimal("calorias_diarias"));
        p.setProteinasDiarias(rs.getBigDecimal("proteinas_diarias"));
        p.setCarbosDiarios(rs.getBigDecimal("carbos_diarios"));
        p.setGrasasDiarias(rs.getBigDecimal("grasas_diarias"));
        p.setFechaCreacion(rs.getDate("fecha_creacion"));
        p.setFechaAsignacion(rs.getDate("fecha_asignacion"));
        p.setActivo(rs.getBoolean("activo"));
        p.setGeneradoPorIa(rs.getBoolean("generado_por_ia"));
        p.setObservaciones(rs.getString("observaciones"));
        return p;
    }
}