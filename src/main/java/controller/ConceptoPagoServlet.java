package controller;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import DAO.AuditoriaDAO;
import DAO.ConceptoPagoDAO;
import modelo.ConceptoPagoModelo;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.text.Normalizer;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * ABM de conceptos de pago (tabla conceptos_pago). Solo ADMIN: el acceso se
 * restringe en RolFilter.
 *
 *   GET  ?action=listar            todos los conceptos (activos e inactivos)
 *   GET  ?action=buscar&id=N       un concepto
 *   POST ?action=guardar           alta (sin id) o edicion (con id)
 *   POST ?action=eliminar&id=N     baja, solo si ningun pago lo usa
 */
@WebServlet("/ConceptoPagoServlet")
public class ConceptoPagoServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(ConceptoPagoServlet.class.getName());

    private final ConceptoPagoDAO dao  = new ConceptoPagoDAO();
    private final Gson            gson = new Gson();

    // GET

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        prepararRespuesta(response);
        String action = valor(request.getParameter("action"));
        try (PrintWriter out = response.getWriter()) {
            switch (action) {
                case "listar": listar(out);                         break;
                case "buscar": buscar(request, response, out);      break;
                default:
                    response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                    error(out, "Acción no válida: " + action);
            }
        }
    }

    // POST

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        request.setCharacterEncoding("UTF-8");
        prepararRespuesta(response);
        String action = valor(request.getParameter("action"));
        try (PrintWriter out = response.getWriter()) {
            switch (action) {
                case "guardar":  guardar(request, response, out);   break;
                case "eliminar": eliminar(request, response, out);  break;
                default:
                    response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                    error(out, "Acción no válida: " + action);
            }
        }
    }

    // Acciones

    private void listar(PrintWriter out) {
        JsonArray arr = new JsonArray();
        List<ConceptoPagoModelo> lista = dao.listarTodos();
        for (ConceptoPagoModelo c : lista) arr.add(aJson(c));
        out.write(gson.toJson(arr));
    }

    private void buscar(HttpServletRequest request, HttpServletResponse response, PrintWriter out) {
        int id = parsearId(request.getParameter("id"));
        ConceptoPagoModelo c = id > 0 ? dao.buscarPorId(id) : null;
        if (c == null) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            error(out, "Concepto no encontrado");
            return;
        }
        out.write(gson.toJson(aJson(c)));
    }

    private void guardar(HttpServletRequest request, HttpServletResponse response, PrintWriter out) {
        String nombre = valor(request.getParameter("nombre")).trim();
        if (nombre.isEmpty()) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            error(out, "El nombre es obligatorio.");
            return;
        }
        if (nombre.length() > 60) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            error(out, "El nombre no puede superar los 60 caracteres.");
            return;
        }
        String plantilla = valor(request.getParameter("plantillaTexto")).trim();
        if (plantilla.length() > 150) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            error(out, "El texto de la plantilla no puede superar los 150 caracteres.");
            return;
        }
        int orden;
        try {
            String o = valor(request.getParameter("orden")).trim();
            orden = o.isEmpty() ? 0 : Integer.parseInt(o);
        } catch (NumberFormatException e) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            error(out, "El orden debe ser un número entero.");
            return;
        }

        ConceptoPagoModelo c = new ConceptoPagoModelo();
        c.setNombre(nombre);
        c.setPlantillaTexto(plantilla.isEmpty() ? null : plantilla);
        c.setOrden(orden);
        c.setActivo(!"false".equals(request.getParameter("activo")));

        int id = parsearId(request.getParameter("id"));
        try {
            if (id > 0) {
                c.setIdConcepto(id);
                if (!dao.actualizar(c)) {
                    response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                    error(out, "No se pudo actualizar el concepto.");
                    return;
                }
                AuditoriaDAO.registrar(request, "conceptos_pago", "EDITAR", id, "Concepto editado: " + nombre);
            } else {
                String codigo = valor(request.getParameter("codigo")).trim();
                codigo = codigo.isEmpty() ? generarCodigo(nombre) : normalizarCodigo(codigo);
                if (codigo.isEmpty()) {
                    response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                    error(out, "No se pudo generar el código. Escribilo con letras y números.");
                    return;
                }
                c.setCodigo(codigo);
                int nuevo = dao.insertar(c);
                if (nuevo <= 0) {
                    response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                    error(out, "No se pudo guardar el concepto.");
                    return;
                }
                AuditoriaDAO.registrar(request, "conceptos_pago", "CREAR", nuevo, "Concepto creado: " + nombre);
            }
            JsonObject ok = new JsonObject();
            ok.addProperty("success", true);
            out.write(gson.toJson(ok));
        } catch (ConceptoPagoDAO.ConceptoException e) {
            response.setStatus(HttpServletResponse.SC_CONFLICT);
            error(out, e.getMessage());
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error guardando concepto de pago", e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            error(out, "Error interno al guardar el concepto.");
        }
    }

    private void eliminar(HttpServletRequest request, HttpServletResponse response, PrintWriter out) {
        int id = parsearId(request.getParameter("id"));
        if (id <= 0) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            error(out, "Id inválido.");
            return;
        }
        try {
            boolean ok = dao.eliminar(id);
            if (ok) AuditoriaDAO.registrar(request, "conceptos_pago", "ELIMINAR", id, "Concepto eliminado");
            JsonObject r = new JsonObject();
            r.addProperty("success", ok);
            if (!ok) r.addProperty("mensaje", "No se pudo eliminar el concepto.");
            out.write(gson.toJson(r));
        } catch (ConceptoPagoDAO.ConceptoException e) {
            response.setStatus(HttpServletResponse.SC_CONFLICT);
            error(out, e.getMessage());
        }
    }

    // Utilidades

    private JsonObject aJson(ConceptoPagoModelo c) {
        JsonObject o = new JsonObject();
        o.addProperty("idConcepto", c.getIdConcepto());
        o.addProperty("codigo", c.getCodigo());
        o.addProperty("nombre", c.getNombre());
        o.addProperty("plantillaTexto", c.getPlantillaTexto() != null ? c.getPlantillaTexto() : "");
        o.addProperty("activo", c.isActivo());
        o.addProperty("orden", c.getOrden());
        return o;
    }

    /** "Cuota Mensual" -> "CUOTA_MENSUAL" (sin tildes, solo A-Z, 0-9 y guion bajo; max 30). */
    private static String generarCodigo(String nombre) {
        return normalizarCodigo(nombre);
    }

    private static String normalizarCodigo(String texto) {
        String s = Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        s = s.toUpperCase().replaceAll("[^A-Z0-9]+", "_").replaceAll("^_+|_+$", "");
        return s.length() > 30 ? s.substring(0, 30) : s;
    }

    private static int parsearId(String s) {
        try { return Integer.parseInt(valor(s).trim()); } catch (NumberFormatException e) { return -1; }
    }

    private void prepararRespuesta(HttpServletResponse response) {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
    }

    private void error(PrintWriter out, String mensaje) {
        JsonObject e = new JsonObject();
        e.addProperty("error", mensaje);
        out.write(gson.toJson(e));
    }

    private static String valor(String v) { return v != null ? v : ""; }
}
