package DAO;

import modelo.DetallePlanEntrenamientoModelo;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.sql.Connection;

public class DetallePlanEntrenamientoDAO {

    private static final Logger LOG = Logger.getLogger(DetallePlanEntrenamientoDAO.class.getName());

    // GUARDAR

    public boolean guardar(DetallePlanEntrenamientoModelo d) {
        try (Connection con = Conexion.getConnection()) {
            return guardar(con, d);
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error guardando detalle plan entrenamiento", e);
            return false;
        }
    }

    public boolean guardar(Connection con, DetallePlanEntrenamientoModelo d) throws SQLException {
        String sql = "INSERT INTO detalle_plan_entrenamiento "
                   + "(id_plan_entrenamiento, id_ejercicio, dia_semana, series, "
                   + "repeticiones, peso_sugerido, descanso_segundos, orden_ejecucion) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, d.getIdPlanEntrenamiento());
            ps.setInt(2, d.getIdEjercicio());
            ps.setInt(3, d.getDiaSemana());
            ps.setInt(4, d.getSeries());
            ps.setInt(5, d.getRepeticiones());
            ps.setBigDecimal(6, d.getPesoSugerido());
            ps.setInt(7, d.getDescansoSegundos());
            ps.setInt(8, d.getOrdenEjecucion());

            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) d.setIdDetalle(rs.getInt(1));
                }
                return true;
            }
        }
        return false;
    }

    // ACTUALIZAR

    public boolean actualizar(DetallePlanEntrenamientoModelo d) {
        try (Connection con = Conexion.getConnection()) {
            return actualizar(con, d);
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error actualizando detalle ID: " + d.getIdDetalle(), e);
            return false;
        }
    }

    public boolean actualizar(Connection con, DetallePlanEntrenamientoModelo d) throws SQLException {
        String sql = "UPDATE detalle_plan_entrenamiento SET "
                   + "id_ejercicio=?, dia_semana=?, series=?, repeticiones=?, "
                   + "peso_sugerido=?, descanso_segundos=?, orden_ejecucion=? "
                   + "WHERE id_detalle=?";

        try (PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, d.getIdEjercicio());
            ps.setInt(2, d.getDiaSemana());
            ps.setInt(3, d.getSeries());
            ps.setInt(4, d.getRepeticiones());
            ps.setBigDecimal(5, d.getPesoSugerido());
            ps.setInt(6, d.getDescansoSegundos());
            ps.setInt(7, d.getOrdenEjecucion());
            ps.setInt(8, d.getIdDetalle());

            return ps.executeUpdate() > 0;
        }
    }

    // LISTAR TODOS

    public List<DetallePlanEntrenamientoModelo> listar() {
        List<DetallePlanEntrenamientoModelo> lista = new ArrayList<>();
        String sql = "SELECT * FROM detalle_plan_entrenamiento ORDER BY id_plan_entrenamiento, dia_semana, orden_ejecucion";

        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(mapear(rs));
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error listando detalles plan entrenamiento", e);
        }
        return lista;
    }

    // LISTAR POR PLAN

    public List<DetallePlanEntrenamientoModelo> listarPorPlan(int idPlan) {
        List<DetallePlanEntrenamientoModelo> lista = new ArrayList<>();
        String sql = "SELECT * FROM detalle_plan_entrenamiento "
                   + "WHERE id_plan_entrenamiento = ? ORDER BY dia_semana, orden_ejecucion";

        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idPlan);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error listando detalles plan ID: " + idPlan, e);
        }
        return lista;
    }

    // LISTAR POR DIA

    public List<DetallePlanEntrenamientoModelo> listarPorDia(int idPlan, int dia) {
        List<DetallePlanEntrenamientoModelo> lista = new ArrayList<>();
        String sql = "SELECT * FROM detalle_plan_entrenamiento "
                   + "WHERE id_plan_entrenamiento = ? AND dia_semana = ? ORDER BY orden_ejecucion";

        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idPlan);
            ps.setInt(2, dia);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error listando detalles por día", e);
        }
        return lista;
    }

    // FIND BY ID

    public DetallePlanEntrenamientoModelo findById(int id) {
        String sql = "SELECT * FROM detalle_plan_entrenamiento WHERE id_detalle = ?";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error buscando detalle ID: " + id, e);
        }
        return null;
    }

    // ELIMINAR

    public boolean eliminar(int id) {
        try (Connection con = Conexion.getConnection()) {
            return eliminar(con, id);
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error eliminando detalle ID: " + id, e);
            return false;
        }
    }

    public boolean eliminar(Connection con, int id) throws SQLException {
        String sql = "DELETE FROM detalle_plan_entrenamiento WHERE id_detalle = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    // ELIMINAR POR PLAN

    public boolean eliminarPorPlan(int idPlan) {
        String sql = "DELETE FROM detalle_plan_entrenamiento WHERE id_plan_entrenamiento = ?";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idPlan);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error eliminando detalles del plan ID: " + idPlan, e);
            return false;
        }
    }

    // MAPPER

    private DetallePlanEntrenamientoModelo mapear(ResultSet rs) throws SQLException {
        DetallePlanEntrenamientoModelo d = new DetallePlanEntrenamientoModelo();
        d.setIdDetalle(rs.getInt("id_detalle"));
        d.setIdPlanEntrenamiento(rs.getInt("id_plan_entrenamiento"));
        d.setIdEjercicio(rs.getInt("id_ejercicio"));
        d.setDiaSemana(rs.getInt("dia_semana"));
        d.setSeries(rs.getInt("series"));
        d.setRepeticiones(rs.getInt("repeticiones"));
        d.setPesoSugerido(rs.getBigDecimal("peso_sugerido"));
        d.setDescansoSegundos(rs.getInt("descanso_segundos"));
        d.setOrdenEjecucion(rs.getInt("orden_ejecucion"));
        return d;
    }
}