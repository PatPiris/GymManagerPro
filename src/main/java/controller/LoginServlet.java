package controller;

import DAO.AuditoriaDAO;
import DAO.Conexion;
import util.Contrasenas;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

@WebServlet("/LoginServlet")
public class LoginServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(LoginServlet.class.getName());

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String username = request.getParameter("username");
        String password = request.getParameter("password");

        if (username == null || password == null || username.trim().isEmpty() || password.trim().isEmpty()) {
            response.sendRedirect("index.jsp?error=empty");
            return;
        }

        // Se busca por usuario y la contraseña se compara con BCrypt (RNF-011)
        String sql = "SELECT id_usuario, username, password, nombre, apellido, rol "
                   + "FROM usuarios WHERE username = ? AND activo = true";

        try (Connection conn = Conexion.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, username.trim());
            try (ResultSet rs = pstmt.executeQuery()) {

                boolean existe = rs.next();
                if (existe && Contrasenas.verificar(password, rs.getString("password"))) {
                    int idUsuario = rs.getInt("id_usuario");

                    // Usuario antiguo con la clave en texto plano: se reemplaza por su hash ahora que se validó
                    if (Contrasenas.requiereActualizacion(rs.getString("password"))) {
                        try (PreparedStatement up = conn.prepareStatement(
                                "UPDATE usuarios SET password = ? WHERE id_usuario = ?")) {
                            up.setString(1, Contrasenas.hashear(password));
                            up.setInt(2, idUsuario);
                            up.executeUpdate();
                        } catch (Exception ex) {
                            LOG.log(Level.WARNING, "No se pudo convertir la contraseña a hash (usuario " + idUsuario + ")", ex);
                        }
                    }

                    // sesion nueva al iniciar sesion (evita reutilizar una sesion anterior)
                    HttpSession vieja = request.getSession(false);
                    if (vieja != null) vieja.invalidate();
                    HttpSession session = request.getSession(true);
                    session.setAttribute("idUsuario", idUsuario);
                    session.setAttribute("username", rs.getString("username"));
                    session.setAttribute("nombre", rs.getString("nombre"));
                    session.setAttribute("apellido", rs.getString("apellido"));
                    session.setAttribute("rol", rs.getString("rol"));
                    LOG.info("LOGIN OK usuario=" + username.trim() + " | referer=" + request.getHeader("Referer")
                            + " | sesion=" + session.getId());
                    AuditoriaDAO.registrarSinRepetir(idUsuario, "usuarios", "LOGIN", idUsuario,
                            "Ingreso al sistema | IP: " + AuditoriaDAO.ip(request), 5);
                    response.sendRedirect("dashboard.jsp");
                } else {
                    // Intento fallido (RNF-015): se guarda usuario, motivo e IP
                    Integer idConocido = existe ? rs.getInt("id_usuario") : null;
                    AuditoriaDAO.registrar(idConocido, "usuarios", "LOGIN_FALLIDO", idConocido,
                            "Usuario: " + AuditoriaDAO.limpiar(recortar(username.trim(), 60))
                            + " | Motivo: " + (existe ? "contraseña incorrecta" : "usuario inexistente o inactivo")
                            + " | IP: " + AuditoriaDAO.ip(request));
                    response.sendRedirect("index.jsp?error=invalid");
                }
            }
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error en el login", e);
            response.sendRedirect("index.jsp?error=db");
        }
    }

    private static String recortar(String t, int max) { return t.length() > max ? t.substring(0, max) : t; }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session != null) {
            Object id = session.getAttribute("idUsuario");
            if (id instanceof Integer) {
                AuditoriaDAO.registrar((Integer) id, "usuarios", "LOGOUT", (Integer) id,
                        "Cierre de sesión | IP: " + AuditoriaDAO.ip(request));
            }
            session.invalidate();
        }
        response.sendRedirect("index.jsp");
    }
}
