package DAO;

import DAO.Conexion;
import modelo.UsuarioModelo;
import util.Contrasenas;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class UsuarioDAO {

    private static final Logger LOG = Logger.getLogger(UsuarioDAO.class.getName());

    // LISTAR

    public List<UsuarioModelo> listar() {
        List<UsuarioModelo> lista = new ArrayList<>();
        String sql = "SELECT id_usuario, username, nombre, apellido, email, telefono, " +
                     "rol, activo, fecha_creacion, ultimo_acceso " +
                     "FROM usuarios ORDER BY id_usuario";

        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                lista.add(mapearUsuario(rs, false));
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error listando usuarios", e);
        }
        return lista;
    }

    // CONTAR ACTIVOS

    /**
     * Consulta COUNT directa — más eficiente que listar().size().
     */
    public int contarActivos() {
        String sql = "SELECT COUNT(*) FROM usuarios WHERE activo = true";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error contando usuarios activos", e);
        }
        return 0;
    }

    // BUSCAR POR ID

    public UsuarioModelo findById(int id) {
        String sql = "SELECT * FROM usuarios WHERE id_usuario = ?";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapearUsuario(rs, true);
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error buscando usuario ID: " + id, e);
        }
        return null;
    }

    // BUSCAR POR USERNAME

    public UsuarioModelo findByUsername(String username) {
        String sql = "SELECT * FROM usuarios WHERE username = ?";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapearUsuario(rs, true);
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error buscando usuario por username: " + username, e);
        }
        return null;
    }

    // AUTENTICAR

    /**
     * Valida usuario y contraseña. La contraseña se guarda como hash BCrypt (RNF-011),
     * por eso se busca por usuario y se compara con Contrasenas.verificar().
     * Si todavia estuviera en texto plano (usuario antiguo), se acepta y se convierte a hash.
     */
    public UsuarioModelo autenticar(String username, String password) {
        String sql = "SELECT * FROM usuarios WHERE username = ? AND activo = true";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && Contrasenas.verificar(password, rs.getString("password"))) {
                    UsuarioModelo u = mapearUsuario(rs, false);
                    if (Contrasenas.requiereActualizacion(rs.getString("password"))) {
                        try (PreparedStatement up = con.prepareStatement(
                                "UPDATE usuarios SET password = ? WHERE id_usuario = ?")) {
                            up.setString(1, Contrasenas.hashear(password));
                            up.setInt(2, u.getIdUsuario());
                            up.executeUpdate();
                        }
                    }
                    return u;
                }
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error autenticando usuario: " + username, e);
        }
        return null;
    }

    // GUARDAR

    public boolean guardar(UsuarioModelo u) {
        String sql = "INSERT INTO usuarios (username, password, nombre, apellido, " +
                     "email, telefono, rol, activo) VALUES (?, ?, ?, ?, ?, ?, ?::rol_tipo, ?)";

        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, u.getUsername());
            ps.setString(2, Contrasenas.hashear(u.getPassword()));   // BCrypt (RNF-011)
            ps.setString(3, u.getNombre());
            ps.setString(4, u.getApellido());
            ps.setString(5, u.getEmail());
            ps.setString(6, u.getTelefono());
            ps.setString(7, u.getRol());
            ps.setBoolean(8, u.isActivo());

            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {  //  try-with-resources
                    if (rs.next()) u.setIdUsuario(rs.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error guardando usuario: " + u.getUsername(), e);
        }
        return false;
    }

    // ACTUALIZAR

    /**
   * Un solo query que incluye o no la contraseña según corresponda.
     * Antes se abrían DOS conexiones innecesariamente.
     */
    public boolean actualizar(UsuarioModelo u) {
        boolean cambiarPassword = u.getPassword() != null && !u.getPassword().isEmpty();

        String sql = cambiarPassword
                ? "UPDATE usuarios SET username=?, password=?, nombre=?, apellido=?, " +
                  "email=?, telefono=?, rol=?::rol_tipo, activo=? WHERE id_usuario=?"
                : "UPDATE usuarios SET username=?, nombre=?, apellido=?, " +
                  "email=?, telefono=?, rol=?::rol_tipo, activo=? WHERE id_usuario=?";

        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            int i = 1;
            ps.setString(i++, u.getUsername());
            if (cambiarPassword) ps.setString(i++, Contrasenas.hashear(u.getPassword()));   // BCrypt (RNF-011)
            ps.setString(i++, u.getNombre());
            ps.setString(i++, u.getApellido());
            ps.setString(i++, u.getEmail());
            ps.setString(i++, u.getTelefono());
            ps.setString(i++, u.getRol());
            ps.setBoolean(i++, u.isActivo());
            ps.setInt(i,     u.getIdUsuario());

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error actualizando usuario ID: " + u.getIdUsuario(), e);
            return false;
        }
    }

    // ACTUALIZAR ÚLTIMO ACCESO

    public boolean actualizarUltimoAcceso(int idUsuario) {
        String sql = "UPDATE usuarios SET ultimo_acceso = CURRENT_TIMESTAMP WHERE id_usuario = ?";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idUsuario);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error actualizando último acceso ID: " + idUsuario, e);
            return false;
        }
    }

    // ELIMINAR (baja lógica — recomendado)

    /**
     * Baja lógica: marca el usuario como inactivo sin borrar el registro.
     * Preserva historial y evita romper relaciones en la BD.
     */
    public boolean eliminar(int id) {
        String sql = "UPDATE usuarios SET activo = false WHERE id_usuario = ?";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error eliminando usuario ID: " + id, e);
            return false;
        }
    }

    // MAPPER

    private UsuarioModelo mapearUsuario(ResultSet rs, boolean incluirPassword) throws SQLException {
        UsuarioModelo u = new UsuarioModelo();
        u.setIdUsuario(rs.getInt("id_usuario"));
        u.setUsername(rs.getString("username"));
        if (incluirPassword) {
            u.setPassword(rs.getString("password"));
        }
        u.setNombre(rs.getString("nombre"));
        u.setApellido(rs.getString("apellido"));
        u.setEmail(rs.getString("email"));
        u.setTelefono(rs.getString("telefono"));
        u.setRol(rs.getString("rol"));
        u.setActivo(rs.getBoolean("activo"));
        u.setFechaCreacion(rs.getTimestamp("fecha_creacion"));
        u.setUltimoAcceso(rs.getTimestamp("ultimo_acceso"));
        return u;
    }
}
