package controller;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import DAO.AuditoriaDAO;
import DAO.TimbradoDAO;
import modelo.TimbradoModelo;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.logging.Level;
import java.util.logging.Logger;

@WebServlet("/TimbradoServlet")
public class TimbradoServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(TimbradoServlet.class.getName());
    private final TimbradoDAO timbradoDAO = new TimbradoDAO();
    private final Gson        gson        = new Gson();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        prepJSON(response);
        String action = defaultStr(request.getParameter("action"));
        try (PrintWriter out = response.getWriter()) {
            switch (action) {
                case "activo": obtenerActivo(out); break;
                case "listar": listar(out); break;
                default:
                    response.setStatus(400);
                    error(out, "Acción no válida: " + action);
            }
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        prepJSON(response);
        String action = defaultStr(request.getParameter("action"));
        try (PrintWriter out = response.getWriter()) {
            switch (action) {
                case "cargar-nuevo": cargarNuevo(out, request, response); break;
                case "editar": editar(out, request, response); break;
                default:
                    response.setStatus(400);
                    error(out, "Acción POST no válida: " + action);
            }
        }
    }

    // OBTENER EL TIMBRADO ACTIVO (para precargar el modal)

    private void obtenerActivo(PrintWriter out) {
        try {
            TimbradoModelo t = timbradoDAO.obtenerActivo();
            JsonObject obj = new JsonObject();
            if (t == null) {
                obj.addProperty("existe", false);
            } else {
                obj.addProperty("existe", true);
                obj.addProperty("idTimbrado", t.getIdTimbrado());
                obj.addProperty("numeroTimbrado", t.getNumeroTimbrado());
                obj.addProperty("puntoExpedicion", t.getPuntoExpedicion());
                obj.addProperty("fechaInicioVigencia", t.getFechaInicioVigencia().toString());
                obj.addProperty("fechaFinVigencia", t.getFechaFinVigencia().toString());
                obj.addProperty("vencido", t.estaVencido());
                obj.addProperty("diasParaVencer", t.diasParaVencer());
            }
            out.write(gson.toJson(obj));
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error obteniendo timbrado activo", e);
            JsonObject obj = new JsonObject();
            obj.addProperty("existe", false);
            out.write(gson.toJson(obj));
        }
    }

    // CARGAR UN TIMBRADO NUEVO

    private void cargarNuevo(PrintWriter out, HttpServletRequest request, HttpServletResponse response) {
        try {
            String numeroTimbrado = request.getParameter("numeroTimbrado");
            String puntoExpedicion = request.getParameter("puntoExpedicion");
            String fechaInicioStr = request.getParameter("fechaInicioVigencia");
            String fechaFinStr = request.getParameter("fechaFinVigencia");

            if (numeroTimbrado == null || numeroTimbrado.trim().isEmpty()) {
                response.setStatus(400);
                error(out, "El número de timbrado es obligatorio");
                return;
            }
            if (fechaInicioStr == null || fechaInicioStr.isEmpty()
                    || fechaFinStr == null || fechaFinStr.isEmpty()) {
                response.setStatus(400);
                error(out, "Las fechas de vigencia son obligatorias");
                return;
            }

            TimbradoModelo nuevo = new TimbradoModelo();
            nuevo.setNumeroTimbrado(numeroTimbrado.trim());
            nuevo.setPuntoExpedicion(puntoExpedicion != null && !puntoExpedicion.isEmpty() ? puntoExpedicion.trim() : "001-001");
            nuevo.setFechaInicioVigencia(java.sql.Date.valueOf(fechaInicioStr));
            nuevo.setFechaFinVigencia(java.sql.Date.valueOf(fechaFinStr));

            if (nuevo.getFechaFinVigencia().before(nuevo.getFechaInicioVigencia())) {
                response.setStatus(400);
                error(out, "La fecha de fin de vigencia no puede ser anterior a la fecha de inicio");
                return;
            }

            boolean ok = timbradoDAO.cargarNuevoTimbrado(nuevo);
            JsonObject resp = new JsonObject();
            resp.addProperty("success", ok);
            resp.addProperty("mensaje", ok
                    ? "Timbrado actualizado correctamente. El timbrado anterior quedó desactivado."
                    : "No se pudo cargar el nuevo timbrado");
            if (ok) resp.addProperty("idTimbrado", nuevo.getIdTimbrado());
            out.write(gson.toJson(resp));

        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error cargando nuevo timbrado", e);
            response.setStatus(500);
            error(out, "Error al cargar el timbrado: " + e.getMessage());
        }
    }

    // HISTORIAL COMPLETO

    private void listar(PrintWriter out) {
        try {
            com.google.gson.JsonArray arr = new com.google.gson.JsonArray();
            for (TimbradoModelo t : timbradoDAO.listarTodos()) {
                JsonObject o = new JsonObject();
                o.addProperty("idTimbrado", t.getIdTimbrado());
                o.addProperty("numeroTimbrado", t.getNumeroTimbrado());
                o.addProperty("puntoExpedicion", t.getPuntoExpedicion());
                o.addProperty("fechaInicioVigencia", t.getFechaInicioVigencia().toString());
                o.addProperty("fechaFinVigencia", t.getFechaFinVigencia().toString());
                o.addProperty("activo", t.isActivo());
                o.addProperty("vencido", t.estaVencido());
                arr.add(o);
            }
            out.write(gson.toJson(arr));
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error listando timbrados", e);
            out.write("[]");
        }
    }

    // MODIFICAR UN TIMBRADO

    private void editar(PrintWriter out, HttpServletRequest request, HttpServletResponse response) {
        try {
            int id;
            try { id = Integer.parseInt(request.getParameter("idTimbrado")); }
            catch (NumberFormatException e) { response.setStatus(400); error(out, "Timbrado no válido"); return; }

            String numero = defaultStr(request.getParameter("numeroTimbrado")).trim();
            String punto = defaultStr(request.getParameter("puntoExpedicion")).trim();
            String ini = defaultStr(request.getParameter("fechaInicioVigencia"));
            String fin = defaultStr(request.getParameter("fechaFinVigencia"));
            boolean confirmarVencido = "true".equals(request.getParameter("confirmarVencido"));

            if (numero.isEmpty()) { response.setStatus(400); error(out, "El número de timbrado es obligatorio"); return; }
            if (!numero.matches("\\d{6,20}")) { response.setStatus(400); error(out, "El número de timbrado debe tener solo dígitos (mínimo 6)"); return; }
            if (punto.isEmpty()) punto = "001-001";
            if (!punto.matches("\\d{3}-\\d{3}")) { response.setStatus(400); error(out, "El punto de expedición debe tener el formato 001-001"); return; }
            if (ini.isEmpty() || fin.isEmpty()) { response.setStatus(400); error(out, "Las fechas de vigencia son obligatorias"); return; }

            TimbradoModelo t = timbradoDAO.obtenerPorId(id);
            if (t == null) { response.setStatus(404); error(out, "El timbrado no existe"); return; }

            t.setNumeroTimbrado(numero);
            t.setPuntoExpedicion(punto);
            try {
                t.setFechaInicioVigencia(java.sql.Date.valueOf(ini));
                t.setFechaFinVigencia(java.sql.Date.valueOf(fin));
            } catch (IllegalArgumentException e) { response.setStatus(400); error(out, "Fecha no válida"); return; }

            if (t.getFechaFinVigencia().before(t.getFechaInicioVigencia())) {
                response.setStatus(400);
                error(out, "La fecha de fin de vigencia no puede ser anterior a la fecha de inicio");
                return;
            }

            JsonObject resp = new JsonObject();
            // Un timbrado activo que queda vencido deja al sistema sin poder facturar
            if (t.isActivo() && t.estaVencido() && !confirmarVencido) {
                resp.addProperty("success", false);
                resp.addProperty("requiereConfirmacion", true);
                resp.addProperty("mensaje", "Con esas fechas el timbrado activo quedaría vencido y no se podrá facturar.");
                out.write(gson.toJson(resp));
                return;
            }

            boolean ok = timbradoDAO.actualizar(t);
            if (ok) {
                AuditoriaDAO.registrar(request, "timbrados", "EDITAR", id,
                        "Timbrado " + numero + " (" + punto + ") vigencia " + ini + " a " + fin);
            }
            resp.addProperty("success", ok);
            resp.addProperty("mensaje", ok ? "Timbrado modificado correctamente." : "No se pudo modificar el timbrado");
            out.write(gson.toJson(resp));
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error modificando timbrado", e);
            response.setStatus(500);
            error(out, "Error al modificar el timbrado: " + e.getMessage());
        }
    }

    private void prepJSON(HttpServletResponse r) { r.setContentType("application/json"); r.setCharacterEncoding("UTF-8"); }
    private void error(PrintWriter out, String msg) { JsonObject e = new JsonObject(); e.addProperty("error", msg); out.write(gson.toJson(e)); }
    private static String defaultStr(String v) { return v != null ? v : ""; }
}
