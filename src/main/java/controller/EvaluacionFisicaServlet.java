package controller;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import DAO.AlumnoDAO;
import DAO.EvaluacionFisicaDAO;
import modelo.AlumnoModelo;
import modelo.EvaluacionFisicaModelo;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

@WebServlet("/EvaluacionFisicaServlet")
public class EvaluacionFisicaServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(EvaluacionFisicaServlet.class.getName());
    private final EvaluacionFisicaDAO evalDAO   = new EvaluacionFisicaDAO();
    private final AlumnoDAO           alumnoDAO = new AlumnoDAO();
    private final Gson                gson      = new Gson();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        prepJSON(response);
        String action = defaultStr(request.getParameter("action"));
        try (PrintWriter out = response.getWriter()) {
            switch (action) {
                case "listar":   listar(out);                       break;
                case "buscar":   buscar(out, request, response);    break;
                case "eliminar": eliminar(out, request, response);  break;
                default:
                    response.setStatus(400);
                    error(out, "Acción no válida");
            }
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        prepJSON(response);
        try (PrintWriter out = response.getWriter()) {
            guardar(out, request, response);
        }
    }

    // LISTAR (optimizado: usa JOIN del DAO, sin findById en loop)

    private void listar(PrintWriter out) {
        try {
            List<EvaluacionFisicaModelo> evals = evalDAO.listar();
            List<JsonObject> result = new ArrayList<>();
            for (EvaluacionFisicaModelo e : evals) {
                result.add(evalToJson(e, true));
            }
            out.write(gson.toJson(result));
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error listando evaluaciones", e);
            out.write("[]");
        }
    }

    // BUSCAR (una sola evaluación: acá sí vale la pena un findById puntual)

    private void buscar(PrintWriter out, HttpServletRequest request, HttpServletResponse response) {
        int id = parsearId(request.getParameter("id"), out, response);
        if (id == -1) return;
        try {
            EvaluacionFisicaModelo e = evalDAO.findById(id);
            if (e == null) { response.setStatus(404); error(out, "Evaluación no encontrada"); return; }
            out.write(gson.toJson(evalToJson(e, false)));
        } catch (Exception ex) {
            LOG.log(Level.SEVERE, "Error buscando evaluación ID: " + id, ex);
            error(out, "Error al buscar");
        }
    }

    private void guardar(PrintWriter out, HttpServletRequest request, HttpServletResponse response) {
        try {
            String idParam = request.getParameter("id");
            boolean esNuevo = (idParam == null || idParam.isEmpty() || idParam.equals("0") || idParam.equals("null"));

            EvaluacionFisicaModelo e = new EvaluacionFisicaModelo();
            e.setIdAlumno(Integer.parseInt(request.getParameter("idAlumno")));
            e.setEvaluador(request.getParameter("evaluador"));
            e.setObservaciones(request.getParameter("observaciones"));

            String fechaStr = request.getParameter("fechaEvaluacion");
            if (fechaStr != null && !fechaStr.isEmpty())
                e.setFechaEvaluacion(java.sql.Date.valueOf(fechaStr));

            String pesoStr    = request.getParameter("peso");
            String alturaStr  = request.getParameter("altura");
            String imcStr     = request.getParameter("imc");
            String grasaStr   = request.getParameter("porcentajeGrasa");
            String muscStr    = request.getParameter("masaMuscular");

            if (pesoStr   != null && !pesoStr.isEmpty())   e.setPeso(new BigDecimal(pesoStr));
            if (alturaStr != null && !alturaStr.isEmpty()) e.setAltura(new BigDecimal(alturaStr));
            if (imcStr    != null && !imcStr.isEmpty())    e.setImc(new BigDecimal(imcStr));
            if (grasaStr  != null && !grasaStr.isEmpty())  e.setPorcentajeGrasa(new BigDecimal(grasaStr));
            if (muscStr   != null && !muscStr.isEmpty())   e.setMasaMuscular(new BigDecimal(muscStr));

            JsonObject resp = new JsonObject();
            if (esNuevo) {
                boolean ok = evalDAO.guardar(e);
                resp.addProperty("success", ok);
                if (ok) resp.addProperty("idEvaluacion", e.getIdEvaluacion());
                resp.addProperty("mensaje", ok ? "Evaluación guardada" : "No se pudo guardar");
            } else {
                e.setIdEvaluacion(Integer.parseInt(idParam));
                boolean ok = evalDAO.actualizar(e);
                resp.addProperty("success", ok);
                resp.addProperty("mensaje", ok ? "Evaluación actualizada" : "No se pudo actualizar");
            }
            out.write(gson.toJson(resp));
        } catch (Exception ex) {
            LOG.log(Level.SEVERE, "Error guardando evaluación", ex);
            response.setStatus(500);
            error(out, "Error al guardar: " + ex.getMessage());
        }
    }

    private void eliminar(PrintWriter out, HttpServletRequest request, HttpServletResponse response) {
        int id = parsearId(request.getParameter("id"), out, response);
        if (id == -1) return;
        try {
            boolean ok = evalDAO.eliminar(id);
            JsonObject resp = new JsonObject();
            resp.addProperty("success", ok);
            resp.addProperty("mensaje", ok ? "Evaluación eliminada" : "No se pudo eliminar");
            out.write(gson.toJson(resp));
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error eliminando evaluación ID: " + id, e);
            error(out, "Error al eliminar");
        }
    }

    /**
     * Convierte la evaluación a JSON. Cuando usarJoin=true (listar), usa los
     * campos nombreAlumnoJoin/apellidoAlumnoJoin que ya trajo el DAO con un
     * único JOIN — evitando así una consulta findById por cada fila (N+1).
     * Cuando usarJoin=false (buscar puntual de una sola evaluación), sí vale
     * la pena resolver el nombre con un findById normal.
     */
    private JsonObject evalToJson(EvaluacionFisicaModelo e, boolean usarJoin) {
        JsonObject obj = new JsonObject();
        obj.addProperty("idEvaluacion",     e.getIdEvaluacion());
        obj.addProperty("idAlumno",         e.getIdAlumno());
        obj.addProperty("fechaEvaluacion",  e.getFechaEvaluacion() != null ? e.getFechaEvaluacion().toString() : "");
        obj.addProperty("peso",             e.getPeso() != null ? e.getPeso().toPlainString() : "");
        obj.addProperty("altura",           e.getAltura() != null ? e.getAltura().toPlainString() : "");
        obj.addProperty("imc",              e.getImc() != null ? e.getImc().toPlainString() : "");
        obj.addProperty("porcentajeGrasa",  e.getPorcentajeGrasa() != null ? e.getPorcentajeGrasa().toPlainString() : "");
        obj.addProperty("masaMuscular",     e.getMasaMuscular() != null ? e.getMasaMuscular().toPlainString() : "");
        obj.addProperty("evaluador",        e.getEvaluador() != null ? e.getEvaluador() : "");
        obj.addProperty("observaciones",    e.getObservaciones() != null ? e.getObservaciones() : "");

        String nombreAlumno;
        if (usarJoin && e.getNombreAlumnoJoin() != null) {
            nombreAlumno = e.getNombreAlumnoJoin() + " " + e.getApellidoAlumnoJoin();
        } else {
            AlumnoModelo a = alumnoDAO.findById(e.getIdAlumno());
            nombreAlumno = a != null ? a.getNombreCompleto() : "Alumno #" + e.getIdAlumno();
        }
        obj.addProperty("nombreAlumno", nombreAlumno);
        return obj;
    }

    private void prepJSON(HttpServletResponse r) { r.setContentType("application/json"); r.setCharacterEncoding("UTF-8"); }
    private void error(PrintWriter out, String msg) { JsonObject e = new JsonObject(); e.addProperty("error", msg); out.write(gson.toJson(e)); }
    private static String defaultStr(String v) { return v != null ? v : ""; }
    private int parsearId(String p, PrintWriter out, HttpServletResponse response) {
        try { return Integer.parseInt(p); }
        catch (NumberFormatException e) { response.setStatus(400); error(out, "ID inválido"); return -1; }
    }
}
