package DAO;

import DAO.Conexion;
import modelo.UsuarioModelo;
import java.sql.*;

public class LoginDAO {

    public static void actualizarUltimoAcceso(int idUsuario) {
        throw new UnsupportedOperationException("Not supported yet."); // Generated from nbfs://nbhost/SystemFileSystem/Templates/Classes/Code/GeneratedMethodBody
    }

    public UsuarioModelo autenticar(String username, String password) {
        String sql = "SELECT id_usuario, username, nombre, apellido, rol, activo " +
                     "FROM usuarios WHERE username = ? AND password = ? AND activo = true";

        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            
            ps.setString(1, username);
            ps.setString(2, password);
            
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    UsuarioModelo usuario = new UsuarioModelo();
                    usuario.setIdUsuario(rs.getInt("id_usuario"));
                    usuario.setUsername(rs.getString("username"));
                    usuario.setNombre(rs.getString("nombre"));
                    usuario.setApellido(rs.getString("apellido"));
                    usuario.setRol(rs.getString("rol"));
                    usuario.setActivo(rs.getBoolean("activo"));
                    return usuario;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }
}