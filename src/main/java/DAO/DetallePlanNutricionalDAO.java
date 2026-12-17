package DAO;

import modelo.DetallePlanNutricionalModelo;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class DetallePlanNutricionalDAO {

    private static final Logger LOG = Logger.getLogger(DetallePlanNutricionalDAO.class.getName());

    // GUARDAR

    public boolean guardar(DetallePlanNutricionalModelo d) {
        try (Connection con = Conexion.getConnection()) {
            return guardar(con, d);
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error guardando detalle plan nutricional", e);
            return false;
        }
    }

    public boolean guardar(Connection con, DetallePlanNutricionalModelo d) throws SQLException {
        String sql = "INSERT INTO detalle_plan_nutricional "
                   + "(id_plan_nutricional, id_alimento, comida, cantidad, "
                   + "calorias_parcial, orden_comida, descripcion, dia_semana, tipo_dia) "
                   + "VALUES (?, ?, ?::comida_tipo, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, d.getIdPlanNutricional());
            if (d.getIdAlimento() != null) ps.setInt(2, d.getIdAlimento());
            else                            ps.setNull(2, Types.INTEGER);
            ps.setString(3, d.getComida());
            ps.setBigDecimal(4, d.getCantidad());
            ps.setBigDecimal(5, d.getCaloriasParcial());
            ps.setInt(6, d.getOrdenComida());
            ps.setString(7, d.getDescripcion());
            if (d.getDiaSemana() != null) ps.setInt(8, d.getDiaSemana());
            else                           ps.setNull(8, Types.INTEGER);
            ps.setString(9, d.getTipoDia());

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

    public boolean actualizar(DetallePlanNutricionalModelo d) {
        try (Connection con = Conexion.getConnection()) {
            return actualizar(con, d);
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error actualizando detalle nutricional ID: " + d.getIdDetalle(), e);
            return false;
        }
    }

    public boolean actualizar(Connection con, DetallePlanNutricionalModelo d) throws SQLException {
        String sql = "UPDATE detalle_plan_nutricional SET "
                   + "id_alimento=?, comida=?::comida_tipo, cantidad=?, calorias_parcial=?, "
                   + "orden_comida=?, descripcion=?, dia_semana=?, tipo_dia=? WHERE id_detalle=?";

        try (PreparedStatement ps = con.prepareStatement(sql)) {

            if (d.getIdAlimento() != null) ps.setInt(1, d.getIdAlimento());
            else                            ps.setNull(1, Types.INTEGER);
            ps.setString(2, d.getComida());
            ps.setBigDecimal(3, d.getCantidad());
            ps.setBigDecimal(4, d.getCaloriasParcial());
            ps.setInt(5, d.getOrdenComida());
            ps.setString(6, d.getDescripcion());
            if (d.getDiaSemana() != null) ps.setInt(7, d.getDiaSemana());
            else                           ps.setNull(7, Types.INTEGER);
            ps.setString(8, d.getTipoDia());
            ps.setInt(9, d.getIdDetalle());

            return ps.executeUpdate() > 0;
        }
    }

    // LISTAR TODOS

    public List<DetallePlanNutricionalModelo> listar() {
        List<DetallePlanNutricionalModelo> lista = new ArrayList<>();
        String sql = "SELECT * FROM detalle_plan_nutricional ORDER BY id_plan_nutricional, dia_semana, orden_comida";

        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(mapear(rs));
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error listando detalles plan nutricional", e);
        }
        return lista;
    }

    // LISTAR POR PLAN (ordenado por día y orden de comida)

    public List<DetallePlanNutricionalModelo> listarPorPlan(int idPlan) {
        List<DetallePlanNutricionalModelo> lista = new ArrayList<>();
        String sql = "SELECT * FROM detalle_plan_nutricional "
                   + "WHERE id_plan_nutricional = ? ORDER BY dia_semana, orden_comida";

        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idPlan);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error listando detalles plan nutricional ID: " + idPlan, e);
        }
        return lista;
    }

    // LISTAR POR DIA

    public List<DetallePlanNutricionalModelo> listarPorDia(int idPlan, int diaSemana) {
        List<DetallePlanNutricionalModelo> lista = new ArrayList<>();
        String sql = "SELECT * FROM detalle_plan_nutricional "
                   + "WHERE id_plan_nutricional = ? AND dia_semana = ? ORDER BY orden_comida";

        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idPlan);
            ps.setInt(2, diaSemana);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error listando detalles por día", e);
        }
        return lista;
    }

    // LISTAR POR COMIDA

    public List<DetallePlanNutricionalModelo> listarPorComida(int idPlan, String comida) {
        List<DetallePlanNutricionalModelo> lista = new ArrayList<>();
        String sql = "SELECT * FROM detalle_plan_nutricional "
                   + "WHERE id_plan_nutricional = ? AND comida = ?::comida_tipo ORDER BY dia_semana, orden_comida";

        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idPlan);
            ps.setString(2, comida);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error listando detalles por comida", e);
        }
        return lista;
    }

    // FIND BY ID

    public DetallePlanNutricionalModelo findById(int id) {
        String sql = "SELECT * FROM detalle_plan_nutricional WHERE id_detalle = ?";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error buscando detalle nutricional ID: " + id, e);
        }
        return null;
    }

    // ELIMINAR

    public boolean eliminar(int id) {
        try (Connection con = Conexion.getConnection()) {
            return eliminar(con, id);
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error eliminando detalle nutricional ID: " + id, e);
            return false;
        }
    }

    public boolean eliminar(Connection con, int id) throws SQLException {
        String sql = "DELETE FROM detalle_plan_nutricional WHERE id_detalle = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    // ELIMINAR POR PLAN

    public boolean eliminarPorPlan(int idPlan) {
        String sql = "DELETE FROM detalle_plan_nutricional WHERE id_plan_nutricional = ?";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idPlan);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error eliminando detalles del plan nutricional ID: " + idPlan, e);
            return false;
        }
    }

    // MAPPER

    private DetallePlanNutricionalModelo mapear(ResultSet rs) throws SQLException {
        DetallePlanNutricionalModelo d = new DetallePlanNutricionalModelo();
        d.setIdDetalle(rs.getInt("id_detalle"));
        d.setIdPlanNutricional(rs.getInt("id_plan_nutricional"));
        int idAlimento = rs.getInt("id_alimento");
        d.setIdAlimento(rs.wasNull() ? null : idAlimento);
        d.setComida(rs.getString("comida"));
        d.setCantidad(rs.getBigDecimal("cantidad"));
        d.setCaloriasParcial(rs.getBigDecimal("calorias_parcial"));
        d.setOrdenComida(rs.getInt("orden_comida"));
        d.setDescripcion(rs.getString("descripcion"));
        int diaSemana = rs.getInt("dia_semana");
        d.setDiaSemana(rs.wasNull() ? null : diaSemana);
        d.setTipoDia(rs.getString("tipo_dia"));
        return d;
    }
}
