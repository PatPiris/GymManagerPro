package DAO;

import modelo.AlumnoModelo;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class AlumnoDAO {

    private static final Logger LOG = Logger.getLogger(AlumnoDAO.class.getName());

    // LISTAR ACTIVOS

    public List<AlumnoModelo> listar() {
        List<AlumnoModelo> lista = new ArrayList<>();
        String sql = "SELECT * FROM alumnos WHERE activo = true ORDER BY apellido, nombre";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(mapear(rs));
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error listando alumnos", e);
        }
        return lista;
    }

    // LISTAR TODOS (activos e inactivos)

    public List<AlumnoModelo> listarTodos() {
        List<AlumnoModelo> lista = new ArrayList<>();
        String sql = "SELECT * FROM alumnos ORDER BY apellido, nombre";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(mapear(rs));
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error listando todos los alumnos", e);
        }
        return lista;
    }

    // CONTAR ACTIVOS

    public int contarActivos() {
        String sql = "SELECT COUNT(*) FROM alumnos WHERE activo = true";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error contando alumnos activos", e);
        }
        return 0;
    }

    // BUSCAR POR ID

    public AlumnoModelo findById(int id) {
        String sql = "SELECT * FROM alumnos WHERE id_alumno = ?";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error buscando alumno ID: " + id, e);
        }
        return null;
    }

    // Alias para compatibilidad
    public AlumnoModelo obtenerPorId(int id) { return findById(id); }
    public AlumnoModelo buscarPorId(int id)   { return findById(id); }

    // BUSCAR POR TOKEN QR (login por QR)

    /**
     * Resuelve un alumno a partir del token codificado en su QR.
     * Se usa en el login por cámara: el frontend lee el QR, envía el
     * token, y este método devuelve el alumno correspondiente (o null
     * si el token no existe / no corresponde a ningún alumno activo).
     */
    public AlumnoModelo findByQrToken(String qrToken) {
        if (qrToken == null || qrToken.trim().isEmpty()) return null;

        String sql = "SELECT * FROM alumnos WHERE qr_token = ? AND activo = true";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, qrToken);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error buscando alumno por qr_token", e);
        }
        return null;
    }

    // GUARDAR TOKEN QR

    /**
     * Persiste el token QR generado para un alumno (llamado justo
     * después de crearlo, o al regenerar su QR).
     */
    public boolean guardarQrToken(int idAlumno, String qrToken) {
        String sql = "UPDATE alumnos SET qr_token = ?, qr_generado_en = NOW() WHERE id_alumno = ?";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, qrToken);
            ps.setInt(2, idAlumno);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error guardando qr_token para alumno ID: " + idAlumno, e);
            return false;
        }
    }

    /**
     * Obtiene solo el qr_token guardado de un alumno (para servir el
     * PNG sin traer todo el registro).
     */
    public String obtenerQrToken(int idAlumno) {
        String sql = "SELECT qr_token FROM alumnos WHERE id_alumno = ?";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idAlumno);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getString("qr_token");
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error obteniendo qr_token de alumno ID: " + idAlumno, e);
        }
        return null;
    }

    // GUARDAR (INSERT)

    public boolean guardar(AlumnoModelo a) {
        String sql = "INSERT INTO alumnos "
                   + "(documento, nombre, apellido, fecha_nacimiento, telefono, email, direccion, "
                   + "contacto_emergencia_nombre, contacto_emergencia_telefono, peso, altura, "
                   + "objetivo, nivel, dias_disponibles, restricciones_medicas, "
                   + "restricciones_alimentarias, fecha_ingreso, activo, observaciones) "
                   + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?::objetivo_tipo,?::nivel_tipo,?,?,?,?,?,?)";

        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            setParams(ps, a);

            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) a.setIdAlumno(rs.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error guardando alumno: " + a.getNombre(), e);
        }
        return false;
    }

    // ACTUALIZAR (UPDATE)

    public boolean actualizar(AlumnoModelo a) {
        String sql = "UPDATE alumnos SET "
                   + "documento=?, nombre=?, apellido=?, fecha_nacimiento=?, telefono=?, "
                   + "email=?, direccion=?, contacto_emergencia_nombre=?, "
                   + "contacto_emergencia_telefono=?, peso=?, altura=?, "
                   + "objetivo=?::objetivo_tipo, nivel=?::nivel_tipo, dias_disponibles=?, "
                   + "restricciones_medicas=?, restricciones_alimentarias=?, "
                   + "fecha_ingreso=?, activo=?, observaciones=? "
                   + "WHERE id_alumno=?";

        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            setParams(ps, a);
            ps.setInt(20, a.getIdAlumno());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error actualizando alumno ID: " + a.getIdAlumno(), e);
            return false;
        }
    }

    // ELIMINAR LÓGICO

    public boolean eliminarLogico(int id) {
        String sql = "UPDATE alumnos SET activo = false WHERE id_alumno = ?";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error eliminando alumno ID: " + id, e);
            return false;
        }
    }

    // RESTAURAR

    public boolean restaurar(int id) {
        String sql = "UPDATE alumnos SET activo = true WHERE id_alumno = ?";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error restaurando alumno ID: " + id, e);
            return false;
        }
    }

    // MAPPER

    private AlumnoModelo mapear(ResultSet rs) throws SQLException {
        AlumnoModelo a = new AlumnoModelo();
        a.setIdAlumno(rs.getInt("id_alumno"));
        a.setDocumento(rs.getString("documento"));
        a.setNombre(rs.getString("nombre"));
        a.setApellido(rs.getString("apellido"));
        a.setFechaNacimiento(rs.getDate("fecha_nacimiento"));
        a.setTelefono(rs.getString("telefono"));
        a.setEmail(rs.getString("email"));
        a.setDireccion(rs.getString("direccion"));
        a.setContactoEmergenciaNombre(rs.getString("contacto_emergencia_nombre"));
        a.setContactoEmergenciaTelefono(rs.getString("contacto_emergencia_telefono"));

        // peso y altura como Double
        double peso = rs.getDouble("peso");
        if (!rs.wasNull()) a.setPeso(peso);
        double altura = rs.getDouble("altura");
        if (!rs.wasNull()) a.setAltura(altura);

        a.setObjetivo(rs.getString("objetivo"));
        a.setNivel(rs.getString("nivel"));

        int dias = rs.getInt("dias_disponibles");
        if (!rs.wasNull()) a.setDiasDisponibles(dias);

        a.setRestriccionesMedicas(rs.getString("restricciones_medicas"));
        a.setRestriccionesAlimentarias(rs.getString("restricciones_alimentarias"));
        a.setFechaIngreso(rs.getDate("fecha_ingreso"));
        a.setActivo(rs.getBoolean("activo"));
        a.setObservaciones(rs.getString("observaciones"));
        return a;
    }

    // HELPER params

    private void setParams(PreparedStatement ps, AlumnoModelo a) throws SQLException {
        ps.setString(1, a.getDocumento());
        ps.setString(2, a.getNombre());
        ps.setString(3, a.getApellido());
        ps.setDate(4, a.getFechaNacimiento());
        ps.setString(5, a.getTelefono());
        ps.setString(6, a.getEmail());
        ps.setString(7, a.getDireccion());
        ps.setString(8, a.getContactoEmergenciaNombre());
        ps.setString(9, a.getContactoEmergenciaTelefono());

        if (a.getPeso() != null)   ps.setDouble(10, a.getPeso());
        else                        ps.setNull(10, Types.NUMERIC);

        if (a.getAltura() != null) ps.setDouble(11, a.getAltura());
        else                        ps.setNull(11, Types.NUMERIC);

        ps.setString(12, a.getObjetivo());
        ps.setString(13, a.getNivel());

        if (a.getDiasDisponibles() != null) ps.setInt(14, a.getDiasDisponibles());
        else                                 ps.setNull(14, Types.INTEGER);

        ps.setString(15, a.getRestriccionesMedicas());
        ps.setString(16, a.getRestriccionesAlimentarias());

        ps.setDate(17, a.getFechaIngreso() != null
                ? a.getFechaIngreso()
                : new java.sql.Date(System.currentTimeMillis()));

        ps.setBoolean(18, a.getActivo() != null ? a.getActivo() : true);
        ps.setString(19, a.getObservaciones());
    }
}
