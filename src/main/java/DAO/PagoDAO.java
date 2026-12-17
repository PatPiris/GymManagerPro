package DAO;

import modelo.PagoModelo;
import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class PagoDAO {

    private static final Logger LOG = Logger.getLogger(PagoDAO.class.getName());

    // GUARDAR

    public boolean guardar(PagoModelo p) {
        String sql = "INSERT INTO pagos "
                   + "(id_alumno, descripcion, monto, fecha_pago, fecha_vencimiento, "
                   + "metodo_pago, estado, observaciones, tasa_iva) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, p.getIdAlumno());
            ps.setString(2, p.getDescripcion());
            ps.setBigDecimal(3, p.getMonto());
            if (p.getFechaPago() != null) ps.setDate(4, p.getFechaPago()); else ps.setNull(4, Types.DATE);
            if (p.getFechaVencimiento() != null) ps.setDate(5, p.getFechaVencimiento()); else ps.setNull(5, Types.DATE);
            ps.setString(6, p.getMetodoPago() != null ? p.getMetodoPago() : "EFECTIVO");
            ps.setString(7, p.getEstado() != null ? p.getEstado() : "PENDIENTE");
            ps.setString(8, p.getObservaciones());
            ps.setInt(9, p.getTasaIva() != null ? p.getTasaIva() : 10);

            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) p.setIdPago(rs.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error guardando pago", e);
        }
        return false;
    }

    // ACTUALIZAR

    public boolean actualizar(PagoModelo p) {
        String sql = "UPDATE pagos SET "
                   + "descripcion=?, monto=?, fecha_pago=?, fecha_vencimiento=?, "
                   + "metodo_pago=?, estado=?, observaciones=?, tasa_iva=? "
                   + "WHERE id_pago=?";

        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, p.getDescripcion());
            ps.setBigDecimal(2, p.getMonto());
            if (p.getFechaPago() != null) ps.setDate(3, p.getFechaPago()); else ps.setNull(3, Types.DATE);
            if (p.getFechaVencimiento() != null) ps.setDate(4, p.getFechaVencimiento()); else ps.setNull(4, Types.DATE);
            ps.setString(5, p.getMetodoPago());
            ps.setString(6, p.getEstado());
            ps.setString(7, p.getObservaciones());
            ps.setInt(8, p.getTasaIva() != null ? p.getTasaIva() : 10);
            ps.setInt(9, p.getIdPago());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error actualizando pago ID: " + p.getIdPago(), e);
            return false;
        }
    }

    // ACTUALIZAR NÚMERO DE FACTURA

    public boolean actualizarNumeroFactura(int idPago, String numeroFactura) {
        String sql = "UPDATE pagos SET numero_factura = ? WHERE id_pago = ?";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, numeroFactura);
            ps.setInt(2, idPago);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error actualizando número de factura del pago ID: " + idPago, e);
            return false;
        }
    }

    // ACTUALIZAR TIMBRADO (ingresado manualmente al generar la factura)

    public boolean actualizarTimbrado(int idPago, String timbrado) {
        String sql = "UPDATE pagos SET timbrado = ? WHERE id_pago = ?";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, timbrado);
            ps.setInt(2, idPago);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error actualizando timbrado del pago ID: " + idPago, e);
            return false;
        }
    }

    // SIGUIENTE NÚMERO DE FACTURA

    public long siguienteNumeroFactura() {
        String sql = "SELECT nextval('seq_numero_factura')";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getLong(1);
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error obteniendo siguiente número de factura", e);
        }
        return 0;
    }

    // LISTAR TODOS (con datos de alumno)

    public List<PagoModelo> listar() {
        List<PagoModelo> lista = new ArrayList<>();
        String sql = "SELECT p.*, a.nombre AS nombre_alumno, a.apellido AS apellido_alumno, "
                   + "a.documento AS documento_alumno "
                   + "FROM pagos p JOIN alumnos a ON a.id_alumno = p.id_alumno "
                   + "ORDER BY p.fecha_creacion DESC";

        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(mapear(rs));
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error listando pagos", e);
        }
        return lista;
    }

    // LISTAR POR ALUMNO

    public List<PagoModelo> listarPorAlumno(int idAlumno) {
        List<PagoModelo> lista = new ArrayList<>();
        String sql = "SELECT p.*, a.nombre AS nombre_alumno, a.apellido AS apellido_alumno, "
                   + "a.documento AS documento_alumno "
                   + "FROM pagos p JOIN alumnos a ON a.id_alumno = p.id_alumno "
                   + "WHERE p.id_alumno = ? ORDER BY p.fecha_creacion DESC";

        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idAlumno);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error listando pagos del alumno ID: " + idAlumno, e);
        }
        return lista;
    }

    // FIND BY ID

    public PagoModelo findById(int id) {
        String sql = "SELECT p.*, a.nombre AS nombre_alumno, a.apellido AS apellido_alumno, "
                   + "a.documento AS documento_alumno "
                   + "FROM pagos p JOIN alumnos a ON a.id_alumno = p.id_alumno "
                   + "WHERE p.id_pago = ?";

        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error buscando pago ID: " + id, e);
        }
        return null;
    }

    // ELIMINAR

    public boolean eliminar(int id) {
        String sql = "DELETE FROM pagos WHERE id_pago = ?";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error eliminando pago ID: " + id, e);
            return false;
        }
    }

    // TOTAL INGRESOS (pagos con estado PAGADO)

    public BigDecimal totalIngresosMes() {
        String sql = "SELECT COALESCE(SUM(monto), 0) FROM pagos "
                   + "WHERE estado = 'PAGADO' "
                   + "AND EXTRACT(MONTH FROM fecha_pago) = EXTRACT(MONTH FROM CURRENT_DATE) "
                   + "AND EXTRACT(YEAR FROM fecha_pago) = EXTRACT(YEAR FROM CURRENT_DATE)";

        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getBigDecimal(1);
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error calculando ingresos del mes", e);
        }
        return BigDecimal.ZERO;
    }

    // CONTAR PENDIENTES/VENCIDOS

    public int contarPendientes() {
        String sql = "SELECT COUNT(*) FROM pagos WHERE estado IN ('PENDIENTE', 'VENCIDO')";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error contando pagos pendientes", e);
        }
        return 0;
    }

    // MAPPER

    private PagoModelo mapear(ResultSet rs) throws SQLException {
        PagoModelo p = new PagoModelo();
        p.setIdPago(rs.getInt("id_pago"));
        p.setIdAlumno(rs.getInt("id_alumno"));
        p.setDescripcion(rs.getString("descripcion"));
        p.setMonto(rs.getBigDecimal("monto"));
        p.setFechaPago(rs.getDate("fecha_pago"));
        p.setFechaVencimiento(rs.getDate("fecha_vencimiento"));
        p.setMetodoPago(rs.getString("metodo_pago"));
        p.setEstado(rs.getString("estado"));
        p.setNumeroFactura(rs.getString("numero_factura"));
        p.setTimbrado(rs.getString("timbrado"));
        p.setTasaIva(rs.getInt("tasa_iva"));
        p.setObservaciones(rs.getString("observaciones"));
        p.setFechaCreacion(rs.getTimestamp("fecha_creacion"));
        p.setNombreAlumno(rs.getString("nombre_alumno"));
        p.setApellidoAlumno(rs.getString("apellido_alumno"));
        p.setDocumentoAlumno(rs.getString("documento_alumno"));
        return p;
    }
}
