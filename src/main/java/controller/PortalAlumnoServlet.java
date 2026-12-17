package controller;

import DAO.Conexion;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Datos propios del portal del alumno (rol ALUMNO). Solo responde con la
 * informacion del alumno de la sesion: el id sale de la sesion
 * (session "idAlumno"), nunca de un parametro, asi un alumno no puede ver
 * datos de otro.
 *
 *   GET ?action=perfil        -> nombre del alumno
 *   GET ?action=vencimientos  -> sus cuotas/pagos con fecha de vencimiento y estado
 *
 * El checklist diario (ejercicios y comidas) lo resuelve SeguimientoDiarioServlet,
 * que ya valida que el alumno solo marque lo suyo.
 */
@WebServlet("/PortalAlumnoServlet")
public class PortalAlumnoServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(PortalAlumnoServlet.class.getName());
    private static final ZoneId ZONA = ZoneId.of("America/Asuncion");
    private final Gson gson = new Gson();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        try (PrintWriter out = response.getWriter()) {
            int idAlumno = idAlumnoSesion(request);
            if (idAlumno <= 0) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                out.write("{\"error\":\"Sesión no válida\"}");
                return;
            }
            String action = request.getParameter("action") == null ? "" : request.getParameter("action");
            switch (action) {
                case "perfil":       perfil(out, request); break;
                case "vencimientos": vencimientos(out, response, idAlumno); break;
                default:
                    response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                    out.write("{\"error\":\"Acción no válida\"}");
            }
        }
    }

    private void perfil(PrintWriter out, HttpServletRequest request) {
        HttpSession s = request.getSession(false);
        JsonObject o = new JsonObject();
        o.addProperty("nombre", texto(s, "nombre"));
        o.addProperty("apellido", texto(s, "apellido"));
        o.addProperty("idAlumno", idAlumnoSesion(request));
        out.write(gson.toJson(o));
    }

    private void vencimientos(PrintWriter out, HttpServletResponse response, int idAlumno) {
        String sql = "SELECT id_pago, descripcion, monto, fecha_pago, fecha_vencimiento, estado, numero_factura "
                   + "FROM pagos WHERE id_alumno = ? "
                   + "ORDER BY (CASE WHEN estado = 'PAGADO' THEN 1 ELSE 0 END), fecha_vencimiento ASC NULLS LAST, id_pago DESC "
                   + "LIMIT 60";
        LocalDate hoy = LocalDate.now(ZONA);
        JsonArray lista = new JsonArray();
        int pendientes = 0, vencidos = 0;
        String proximo = null;

        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idAlumno);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Date venc = rs.getDate("fecha_vencimiento");
                    Date pago = rs.getDate("fecha_pago");
                    String estadoBd = rs.getString("estado") == null ? "PENDIENTE" : rs.getString("estado");

                    // Estado "real": un pendiente con vencimiento pasado se muestra como VENCIDO
                    String estado = estadoBd;
                    Long dias = null;   // positivo = faltan, negativo = atraso
                    if (venc != null) dias = ChronoUnit.DAYS.between(hoy, venc.toLocalDate());
                    if (!"PAGADO".equals(estadoBd) && dias != null && dias < 0) estado = "VENCIDO";

                    if ("PENDIENTE".equals(estado)) {
                        pendientes++;
                        if (proximo == null && venc != null) proximo = venc.toString();
                    }
                    if ("VENCIDO".equals(estado)) vencidos++;

                    JsonObject o = new JsonObject();
                    o.addProperty("idPago", rs.getInt("id_pago"));
                    o.addProperty("descripcion", rs.getString("descripcion") == null ? "" : rs.getString("descripcion"));
                    o.addProperty("monto", rs.getBigDecimal("monto") == null ? "0" : rs.getBigDecimal("monto").toPlainString());
                    o.addProperty("fechaPago", pago == null ? "" : pago.toString());
                    o.addProperty("fechaVencimiento", venc == null ? "" : venc.toString());
                    o.addProperty("estado", estado);
                    if (dias != null && !"PAGADO".equals(estado)) o.addProperty("dias", dias);
                    lista.add(o);
                }
            }
            JsonObject res = new JsonObject();
            res.add("pagos", lista);
            res.addProperty("pendientes", pendientes);
            res.addProperty("vencidos", vencidos);
            if (proximo != null) res.addProperty("proximoVencimiento", proximo);
            out.write(gson.toJson(res));
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error cargando vencimientos del alumno " + idAlumno, e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            out.write("{\"error\":\"No se pudieron cargar los vencimientos\"}");
        }
    }

    // Sesion

    private int idAlumnoSesion(HttpServletRequest request) {
        HttpSession s = request.getSession(false);
        if (s == null || !"ALUMNO".equals(s.getAttribute("rol"))) return 0;
        Object v = s.getAttribute("idAlumno");
        return (v instanceof Number) ? ((Number) v).intValue() : 0;
    }

    private static String texto(HttpSession s, String clave) {
        Object v = s == null ? null : s.getAttribute(clave);
        return v == null ? "" : v.toString();
    }
}
