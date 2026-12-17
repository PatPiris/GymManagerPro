package controller;

import DAO.AlumnoDAO;
import DAO.Conexion;
import modelo.AlumnoModelo;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.google.gson.JsonObject;
import com.google.gson.Gson;

/**
 * Login del alumno mediante escaneo de QR (rol ALUMNO).
 *
 * Flujo:
 *   1) El frontend (html5-qrcode) lee el código QR con la cámara y
 *      obtiene el token (texto plano codificado en el QR).
 *   2) Envía ese token acá por POST.
 *   3) Se resuelve el alumno dueño de ese token (AlumnoDAO.findByQrToken).
 *   4) Se crea la sesión igual que LoginServlet, pero con rol "ALUMNO"
 *      y el idAlumno correspondiente (no hay password: el QR ES la
 *      credencial).
 *   5) Se registra el acceso en log_accesos_alumno para las
 *      estadísticas de horario más transcurrido / cantidad de logins.
 *
 * Responde JSON (no hace sendRedirect) porque el frontend necesita
 * confirmar la lectura antes de redirigir, mostrando "Bienvenido,
 * <nombre>" en la propia pantalla de escaneo.
 */
@WebServlet("/LoginQRServlet")
public class LoginQRServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(LoginQRServlet.class.getName());
    private final AlumnoDAO alumnoDAO = new AlumnoDAO();
    private final Gson gson = new Gson();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        String token = request.getParameter("token");

        try (PrintWriter out = response.getWriter()) {

            if (token == null || token.trim().isEmpty()) {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                escribirError(out, "QR inválido o vacío");
                return;
            }

            AlumnoModelo alumno = alumnoDAO.findByQrToken(token.trim());

            if (alumno == null) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                escribirError(out, "QR no reconocido o alumno inactivo");
                return;
            }

            // Crear sesión, mismo patrón que LoginServlet
            HttpSession session = request.getSession();
            session.setAttribute("rol", "ALUMNO");
            session.setAttribute("idAlumno", alumno.getIdAlumno());
            session.setAttribute("nombre", alumno.getNombre());
            session.setAttribute("apellido", alumno.getApellido());
            // Alumno no tiene "username" propio en usuarios necesariamente;
            // se usa el documento como identificador de sesión legible.
            session.setAttribute("username", alumno.getDocumento());

            registrarAcceso(alumno.getIdAlumno(), request.getRemoteAddr());

            JsonObject json = new JsonObject();
            json.addProperty("success", true);
            json.addProperty("nombre", alumno.getNombre());
            json.addProperty("apellido", alumno.getApellido());
            json.addProperty("redirect", "portal-alumno.jsp");
            out.write(gson.toJson(json));

            LOG.info("Login QR exitoso — alumno ID: " + alumno.getIdAlumno());

        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error en login QR", e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            try (PrintWriter out = response.getWriter()) {
                escribirError(out, "Error interno al procesar el login");
            }
        }
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // Logout del alumno: mismo patrón que LoginServlet.doGet()
        HttpSession session = request.getSession(false);
        if (session != null) session.invalidate();
        response.sendRedirect("index.jsp");
    }

    // Registrar acceso para analítica (horario más transcurrido, etc.)

    private void registrarAcceso(int idAlumno, String ipOrigen) {
        String sql = "INSERT INTO log_accesos_alumno (id_alumno, metodo_ingreso, ip_origen) "
                   + "VALUES (?, 'QR', ?)";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idAlumno);
            ps.setString(2, ipOrigen);
            ps.executeUpdate();
        } catch (SQLException e) {
            // No debe interrumpir el login si falla el log de acceso.
            LOG.log(Level.WARNING, "No se pudo registrar el acceso QR del alumno ID: " + idAlumno, e);
        }
    }

    private void escribirError(PrintWriter out, String mensaje) {
        JsonObject error = new JsonObject();
        error.addProperty("success", false);
        error.addProperty("error", mensaje);
        out.write(gson.toJson(error));
    }
}
