package DAO;

import modelo.TimbradoModelo;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class TimbradoDAO {

    private static final Logger LOG = Logger.getLogger(TimbradoDAO.class.getName());

    // OBTENER EL TIMBRADO ACTUALMENTE ACTIVO

    public TimbradoModelo obtenerActivo() {
        String sql = "SELECT * FROM timbrados WHERE activo = true LIMIT 1";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return mapear(rs);
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error obteniendo timbrado activo", e);
        }
        return null;
    }

    // LISTAR HISTORIAL COMPLETO (activos e inactivos)

    public List<TimbradoModelo> listarTodos() {
        List<TimbradoModelo> lista = new ArrayList<>();
        String sql = "SELECT * FROM timbrados ORDER BY fecha_creacion DESC";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(mapear(rs));
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error listando historial de timbrados", e);
        }
        return lista;
    }

    // OBTENER POR ID

    public TimbradoModelo obtenerPorId(int id) {
        String sql = "SELECT * FROM timbrados WHERE id_timbrado = ?";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error obteniendo timbrado " + id, e);
        }
        return null;
    }

    // MODIFICAR UN TIMBRADO EXISTENTE (numero, punto de expedicion y vigencia)

    public boolean actualizar(TimbradoModelo t) {
        String sql = "UPDATE timbrados SET numero_timbrado = ?, punto_expedicion = ?, "
                   + "fecha_inicio_vigencia = ?, fecha_fin_vigencia = ? WHERE id_timbrado = ?";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, t.getNumeroTimbrado());
            ps.setString(2, t.getPuntoExpedicion());
            ps.setDate(3, t.getFechaInicioVigencia());
            ps.setDate(4, t.getFechaFinVigencia());
            ps.setInt(5, t.getIdTimbrado());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error actualizando timbrado " + t.getIdTimbrado(), e);
            return false;
        }
    }

    // CARGAR UN TIMBRADO NUEVO (desactiva el anterior automaticamente)

    /**
     * Inserta el timbrado nuevo y desactiva el anterior en una unica
     * transaccion, para no dejar nunca dos timbrados activos a la vez
     * (ademas de la restriccion a nivel de indice unico parcial en la BD).
     */
    public boolean cargarNuevoTimbrado(TimbradoModelo nuevo) {
        String sqlDesactivar = "UPDATE timbrados SET activo = false WHERE activo = true";
        String sqlInsertar = "INSERT INTO timbrados "
                           + "(numero_timbrado, punto_expedicion, fecha_inicio_vigencia, fecha_fin_vigencia, activo) "
                           + "VALUES (?, ?, ?, ?, true)";

        Connection con = null;
        try {
            con = Conexion.getConnection();
            con.setAutoCommit(false);

            try (PreparedStatement psDesactivar = con.prepareStatement(sqlDesactivar)) {
                psDesactivar.executeUpdate();
            }

            try (PreparedStatement psInsertar = con.prepareStatement(sqlInsertar, Statement.RETURN_GENERATED_KEYS)) {
                psInsertar.setString(1, nuevo.getNumeroTimbrado());
                psInsertar.setString(2, nuevo.getPuntoExpedicion());
                psInsertar.setDate(3, nuevo.getFechaInicioVigencia());
                psInsertar.setDate(4, nuevo.getFechaFinVigencia());
                psInsertar.executeUpdate();

                try (ResultSet rs = psInsertar.getGeneratedKeys()) {
                    if (rs.next()) nuevo.setIdTimbrado(rs.getInt(1));
                }
            }

            con.commit();
            return true;

        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error cargando nuevo timbrado", e);
            if (con != null) {
                try { con.rollback(); } catch (SQLException ex) { LOG.log(Level.SEVERE, "Error en rollback", ex); }
            }
            return false;
        } finally {
            if (con != null) {
                try { con.setAutoCommit(true); con.close(); } catch (SQLException ex) { /* ignorar */ }
            }
        }
    }

    // MAPPER

    private TimbradoModelo mapear(ResultSet rs) throws SQLException {
        TimbradoModelo t = new TimbradoModelo();
        t.setIdTimbrado(rs.getInt("id_timbrado"));
        t.setNumeroTimbrado(rs.getString("numero_timbrado"));
        t.setPuntoExpedicion(rs.getString("punto_expedicion"));
        t.setFechaInicioVigencia(rs.getDate("fecha_inicio_vigencia"));
        t.setFechaFinVigencia(rs.getDate("fecha_fin_vigencia"));
        t.setActivo(rs.getBoolean("activo"));
        t.setFechaCreacion(rs.getTimestamp("fecha_creacion"));
        return t;
    }
}
