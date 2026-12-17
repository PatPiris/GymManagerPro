package controller;

import DAO.AuditoriaDAO;
import DAO.LicenciaDAO;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import modelo.LicenciaModelo;
import util.Licencia;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.format.DateTimeFormatter;

/**
 * Estado y activación de la licencia.
 *
 *   GET  ?action=estado      estado de la licencia (cualquier usuario con sesión)
 *   POST ?action=activar     activa una clave (solo ADMIN)   clave=...&titular=...
 *   POST ?action=quitar      quita la licencia (solo ADMIN)
 */
@WebServlet("/LicenciaServlet")
public class LicenciaServlet extends HttpServlet {

    private final LicenciaDAO dao = new LicenciaDAO();
    private final Gson gson = new Gson();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        prepararRespuesta(response);
        try (PrintWriter out = response.getWriter()) {
            if ("estado".equals(request.getParameter("action"))) {
                out.write(gson.toJson(estado()));
            } else {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                out.write("{\"success\":false,\"mensaje\":\"Acción no válida\"}");
            }
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        request.setCharacterEncoding("UTF-8");
        prepararRespuesta(response);
        try (PrintWriter out = response.getWriter()) {
            if (!esAdmin(request)) {
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                out.write("{\"success\":false,\"mensaje\":\"Solo el administrador puede gestionar la licencia\"}");
                return;
            }
            String action = request.getParameter("action");
            if ("activar".equals(action)) {
                activar(request, response, out);
            } else if ("quitar".equals(action)) {
                boolean ok = dao.quitar();
                if (ok) AuditoriaDAO.registrar(request, "licencia", "ELIMINAR", null, "Licencia quitada");
                out.write(respuesta(ok, ok ? "Licencia quitada. El sistema volvió a la versión de demostración."
                                           : "No se pudo quitar la licencia"));
            } else {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                out.write(respuesta(false, "Acción no válida"));
            }
        }
    }

    private void activar(HttpServletRequest request, HttpServletResponse response, PrintWriter out) {
        String clave   = request.getParameter("clave");
        String titular = request.getParameter("titular");
        if (titular != null) titular = titular.trim();
        if (titular == null || titular.isEmpty()) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            out.write(respuesta(false, "Ingrese el nombre del titular de la licencia"));
            return;
        }
        Licencia.Datos datos;
        try {
            datos = Licencia.validar(clave);
        } catch (IllegalArgumentException e) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            out.write(respuesta(false, e.getMessage()));
            return;
        }
        boolean ok = dao.activar(clave, datos, titular);
        if (ok) {
            AuditoriaDAO.registrar(request, "licencia", "CREAR", null,
                    "Licencia " + datos.tipo + " activada para " + titular);
        }
        out.write(respuesta(ok, ok ? "Licencia " + datos.tipo + " activada correctamente"
                                   : "No se pudo guardar la licencia"));
    }

    private JsonObject estado() {
        LicenciaModelo l = dao.obtener();
        JsonObject j = new JsonObject();
        j.addProperty("tipo", l.getTipo());
        j.addProperty("titular", l.getTitular());
        j.addProperty("tieneLicencia", l.tieneLicencia());
        j.addProperty("sinVencimiento", l.sinVencimiento());
        j.addProperty("vencida", l.isVencida());
        if (l.getVencimiento() != null && !l.sinVencimiento()) {
            j.addProperty("vencimiento", l.getVencimiento().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
            j.addProperty("diasRestantes", l.diasRestantes());
        }
        j.addProperty("limiteAlumnos", l.limiteAlumnos());
        j.addProperty("limiteUsuarios", l.limiteUsuarios());
        j.addProperty("alumnosActivos", dao.contarAlumnosActivos());
        j.addProperty("usuarios", dao.contarUsuarios());
        return j;
    }

    private boolean esAdmin(HttpServletRequest request) {
        HttpSession s = request.getSession(false);
        return s != null && "ADMIN".equals(s.getAttribute("rol"));
    }

    private String respuesta(boolean ok, String mensaje) {
        JsonObject j = new JsonObject();
        j.addProperty("success", ok);
        j.addProperty("mensaje", mensaje);
        return gson.toJson(j);
    }

    private void prepararRespuesta(HttpServletResponse r) {
        r.setContentType("application/json");
        r.setCharacterEncoding("UTF-8");
    }
}
