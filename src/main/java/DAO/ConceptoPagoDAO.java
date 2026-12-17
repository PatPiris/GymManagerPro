package DAO;

import modelo.ConceptoPagoModelo;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class ConceptoPagoDAO {

    private static final Logger LOG = Logger.getLogger(ConceptoPagoDAO.class.getName());

    // Codigo SQL de "violacion de unicidad" y de "clave foranea" en PostgreSQL
    private static final String SQLSTATE_UNICO = "23505";
    private static final String SQLSTATE_FK    = "23503";

    /** Error de negocio con un mensaje que se le puede mostrar al usuario. */
    public static class ConceptoException extends Exception {
        public ConceptoException(String mensaje) { super(mensaje); }
    }

    // LISTAR SOLO LOS CONCEPTOS ACTIVOS (para el desplegable de Pagos)

    public List<ConceptoPagoModelo> listarActivos() {
        List<ConceptoPagoModelo> lista = new ArrayList<>();
        String sql = "SELECT * FROM conceptos_pago WHERE activo = true ORDER BY orden, nombre";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(mapear(rs));
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error listando conceptos de pago activos", e);
        }
        return lista;
    }

    // LISTAR TODOS (activos e inactivos, para la pantalla de ABM)

    public List<ConceptoPagoModelo> listarTodos() {
        List<ConceptoPagoModelo> lista = new ArrayList<>();
        String sql = "SELECT * FROM conceptos_pago ORDER BY orden, nombre";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(mapear(rs));
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error listando conceptos de pago", e);
        }
        return lista;
    }

    // BUSCAR POR ID

    public ConceptoPagoModelo buscarPorId(int id) {
        String sql = "SELECT * FROM conceptos_pago WHERE id_concepto = ?";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error buscando concepto de pago " + id, e);
        }
        return null;
    }

    // INSERTAR

    /** Devuelve el id generado. Lanza ConceptoException si el codigo ya existe. */
    public int insertar(ConceptoPagoModelo c) throws ConceptoException {
        String sql = "INSERT INTO conceptos_pago (codigo, nombre, plantilla_texto, activo, orden) "
                   + "VALUES (?, ?, ?, ?, ?) RETURNING id_concepto";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, c.getCodigo());
            ps.setString(2, c.getNombre());
            ps.setString(3, c.getPlantillaTexto());
            ps.setBoolean(4, c.isActivo());
            ps.setInt(5, c.getOrden());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            if (SQLSTATE_UNICO.equals(e.getSQLState())) {
                throw new ConceptoException("Ya existe un concepto con el código " + c.getCodigo() + ".");
            }
            LOG.log(Level.SEVERE, "Error insertando concepto de pago", e);
        }
        return -1;
    }

    // ACTUALIZAR

    /** El codigo no se modifica: los pagos y las plantillas pueden depender de el. */
    public boolean actualizar(ConceptoPagoModelo c) {
        String sql = "UPDATE conceptos_pago SET nombre = ?, plantilla_texto = ?, activo = ?, orden = ? "
                   + "WHERE id_concepto = ?";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, c.getNombre());
            ps.setString(2, c.getPlantillaTexto());
            ps.setBoolean(3, c.isActivo());
            ps.setInt(4, c.getOrden());
            ps.setInt(5, c.getIdConcepto());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error actualizando concepto de pago " + c.getIdConcepto(), e);
            return false;
        }
    }

    // ELIMINAR

    /**
     * Elimina el concepto solo si ningun pago lo usa; si esta en uso, lanza
     * ConceptoException para que el usuario lo desactive en lugar de borrarlo.
     */
    public boolean eliminar(int id) throws ConceptoException {
        try (Connection con = Conexion.getConnection()) {
            if (enUso(con, id)) {
                throw new ConceptoException("El concepto tiene pagos registrados. Desactivalo en lugar de eliminarlo.");
            }
            try (PreparedStatement ps = con.prepareStatement("DELETE FROM conceptos_pago WHERE id_concepto = ?")) {
                ps.setInt(1, id);
                return ps.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            if (SQLSTATE_FK.equals(e.getSQLState())) {
                throw new ConceptoException("El concepto tiene pagos registrados. Desactivalo en lugar de eliminarlo.");
            }
            LOG.log(Level.SEVERE, "Error eliminando concepto de pago " + id, e);
            return false;
        }
    }

    /** Revisa si algun pago usa el concepto. Si la tabla pagos no tiene esa columna, devuelve false. */
    private boolean enUso(Connection con, int id) {
        try (PreparedStatement ps = con.prepareStatement("SELECT 1 FROM pagos WHERE id_concepto = ? LIMIT 1")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            return false;   // la columna no existe: lo decide la clave foranea (si la hay)
        }
    }

    // MAPPER

    private ConceptoPagoModelo mapear(ResultSet rs) throws SQLException {
        ConceptoPagoModelo c = new ConceptoPagoModelo();
        c.setIdConcepto(rs.getInt("id_concepto"));
        c.setCodigo(rs.getString("codigo"));
        c.setNombre(rs.getString("nombre"));
        c.setPlantillaTexto(rs.getString("plantilla_texto"));
        c.setActivo(rs.getBoolean("activo"));
        c.setOrden(rs.getInt("orden"));
        return c;
    }
}
