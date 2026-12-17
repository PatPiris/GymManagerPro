package controller;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import DAO.AlumnoDAO;
import DAO.Conexion;
import DAO.DetallePlanNutricionalDAO;
import DAO.PlanNutricionalDAO;
import modelo.AlumnoModelo;
import modelo.DetallePlanNutricionalModelo;
import modelo.PlanNutricionalModelo;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

@WebServlet("/PlanNutricionalServlet")
public class PlanNutricionalServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(PlanNutricionalServlet.class.getName());
    private final PlanNutricionalDAO        planDAO    = new PlanNutricionalDAO();
    private final DetallePlanNutricionalDAO detalleDAO = new DetallePlanNutricionalDAO();
    private final AlumnoDAO                 alumnoDAO  = new AlumnoDAO();
    private final Gson                      gson       = new Gson();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        prepJSON(response);
        String action = defaultStr(request.getParameter("action"));
        try (PrintWriter out = response.getWriter()) {
            switch (action) {
                case "listar":   listar(out);                       break;
                case "detalle":  detalle(out, request, response);   break;
                case "eliminar": eliminar(out, request, response);  break;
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
                case "guardar-editado": guardarEditado(out, request, response); break;
                default:
                    response.setStatus(400);
                    error(out, "Acción POST no válida: " + action);
            }
        }
    }

    private void listar(PrintWriter out) {
        try {
            List<PlanNutricionalModelo> planes = planDAO.listarActivos();
            List<JsonObject> result = new ArrayList<>();
            for (PlanNutricionalModelo p : planes) {
                JsonObject obj = new JsonObject();
                obj.addProperty("idPlanNutricional",  p.getIdPlanNutricional());
                obj.addProperty("idAlumno",           p.getIdAlumno());
                obj.addProperty("nombre",             p.getNombre());
                obj.addProperty("objetivo",           p.getObjetivo());
                obj.addProperty("caloriasDiarias",    p.getCaloriasDiarias() != null ? p.getCaloriasDiarias().toPlainString() : "0");
                obj.addProperty("proteinasDiarias",   p.getProteinasDiarias() != null ? p.getProteinasDiarias().toPlainString() : "0");
                obj.addProperty("carbosDiarios",      p.getCarbosDiarios() != null ? p.getCarbosDiarios().toPlainString() : "0");
                obj.addProperty("grasasDiarias",      p.getGrasasDiarias() != null ? p.getGrasasDiarias().toPlainString() : "0");
                obj.addProperty("fechaAsignacion",    p.getFechaAsignacion() != null ? p.getFechaAsignacion().toString() : "");
                obj.addProperty("generadoPorIa",      p.isGeneradoPorIa());
                AlumnoModelo a = alumnoDAO.findById(p.getIdAlumno());
                obj.addProperty("nombreAlumno", a != null ? a.getNombreCompleto() : "Alumno #" + p.getIdAlumno());
                result.add(obj);
            }
            out.write(gson.toJson(result));
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error listando planes nutricionales", e);
            out.write("[]");
        }
    }

    private void detalle(PrintWriter out, HttpServletRequest request, HttpServletResponse response) {
        int id = parsearId(request.getParameter("id"), out, response);
        if (id == -1) return;
        try {
            List<DetallePlanNutricionalModelo> detalles = detalleDAO.listarPorPlan(id);
            List<JsonObject> result = new ArrayList<>();
            for (DetallePlanNutricionalModelo d : detalles) {
                JsonObject obj = new JsonObject();
                obj.addProperty("idDetalle",         d.getIdDetalle());
                obj.addProperty("comida",            d.getComida());
                obj.addProperty("descripcion",       d.getDescripcion());
                obj.addProperty("cantidad",          d.getCantidad() != null ? d.getCantidad().toPlainString() : "1");
                obj.addProperty("caloriasParcial",   d.getCaloriasParcial() != null ? d.getCaloriasParcial().toPlainString() : "0");
                obj.addProperty("ordenComida",       d.getOrdenComida());
                if (d.getDiaSemana() != null) obj.addProperty("diaSemana", d.getDiaSemana());
                obj.addProperty("tipoDia", d.getTipoDia() != null ? d.getTipoDia() : "");
                result.add(obj);
            }
            out.write(gson.toJson(result));
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error obteniendo detalle plan nutricional ID: " + id, e);
            out.write("[]");
        }
    }

    private void eliminar(PrintWriter out, HttpServletRequest request, HttpServletResponse response) {
        int id = parsearId(request.getParameter("id"), out, response);
        if (id == -1) return;
        try {
            boolean ok = planDAO.eliminar(id);
            JsonObject resp = new JsonObject();
            resp.addProperty("success", ok);
            resp.addProperty("mensaje", ok ? "Plan eliminado" : "No se pudo eliminar");
            out.write(gson.toJson(resp));
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error eliminando plan nutricional ID: " + id, e);
            error(out, "Error al eliminar");
        }
    }

    // GUARDAR EDICIÓN

    private void guardarEditado(PrintWriter out, HttpServletRequest request, HttpServletResponse response) {
        try {
            int idPlan = Integer.parseInt(request.getParameter("idPlan"));

            PlanNutricionalModelo plan = planDAO.findById(idPlan);
            if (plan == null) {
                response.setStatus(404);
                error(out, "Plan no encontrado");
                return;
            }

            String nombre        = request.getParameter("nombre");
            String objetivo      = request.getParameter("objetivo");
            String calorias      = request.getParameter("calorias");
            String proteinas     = request.getParameter("proteinas");
            String carbohidratos = request.getParameter("carbohidratos");
            String grasas        = request.getParameter("grasas");

            if (nombre   != null && !nombre.isEmpty())   plan.setNombre(nombre);
            if (objetivo != null && !objetivo.isEmpty()) plan.setObjetivo(objetivo);
            if (calorias      != null && !calorias.isEmpty())      plan.setCaloriasDiarias(parsearBD(calorias));
            if (proteinas     != null && !proteinas.isEmpty())     plan.setProteinasDiarias(parsearBD(proteinas));
            if (carbohidratos != null && !carbohidratos.isEmpty()) plan.setCarbosDiarios(parsearBD(carbohidratos));
            if (grasas        != null && !grasas.isEmpty())        plan.setGrasasDiarias(parsearBD(grasas));

            // Cabecera y detalle se guardan en una sola transacción (commit / rollback)
            try (Connection con = Conexion.getConnection()) {
                con.setAutoCommit(false);
                try {
                    if (!planDAO.actualizar(con, plan)) throw new SQLException("No se pudo actualizar el plan");

                    String[] eliminados = request.getParameterValues("detallesEliminados[]");
                    if (eliminados != null) {
                        for (String idStr : eliminados) {
                            int idElim = parsearInt(idStr);
                            if (idElim > 0) detalleDAO.eliminar(con, idElim);
                        }
                    }

                    String[] idDetalles    = request.getParameterValues("idDetalle[]");
                    String[] comidas       = request.getParameterValues("comida[]");
                    String[] descripciones = request.getParameterValues("descripcion[]");
                    String[] diasSemana    = request.getParameterValues("diaSemana[]");
                    String[] tiposDia      = request.getParameterValues("tipoDia[]");
                    String[] ordenes       = request.getParameterValues("ordenComida[]");

                    if (comidas != null) {
                        for (int i = 0; i < comidas.length; i++) {
                            String descripcion = valorEn(descripciones, i, "");
                            if (descripcion == null || descripcion.trim().isEmpty()) continue;

                            DetallePlanNutricionalModelo det = new DetallePlanNutricionalModelo();
                            det.setIdPlanNutricional(idPlan);
                            det.setIdAlimento(null);
                            det.setComida(comidas[i]);
                            det.setDescripcion(descripcion);
                            det.setCantidad(BigDecimal.ONE);
                            det.setCaloriasParcial(BigDecimal.ZERO);
                            det.setOrdenComida(parsearInt(valorEn(ordenes, i, String.valueOf(i + 1))));
                            det.setDiaSemana(parsearInt(valorEn(diasSemana, i, "0")));
                            det.setTipoDia(valorEn(tiposDia, i, "estricto"));

                            int idDetalle = parsearInt(valorEn(idDetalles, i, "0"));

                            if (idDetalle > 0) {
                                det.setIdDetalle(idDetalle);
                                if (!detalleDAO.actualizar(con, det)) throw new SQLException("No se pudo actualizar un detalle del plan");
                            } else {
                                if (!detalleDAO.guardar(con, det)) throw new SQLException("No se pudo guardar un detalle del plan");
                            }
                        }
                    }
                    con.commit();
                } catch (Exception ex) {
                    con.rollback();
                    throw ex;
                }
            }

            JsonObject resp = new JsonObject();
            resp.addProperty("success", true);
            resp.addProperty("mensaje", "Plan nutricional actualizado correctamente");
            out.write(gson.toJson(resp));
            LOG.info("Plan nutricional editado ID: " + idPlan);

        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error guardando edición del plan nutricional", e);
            response.setStatus(500);
            error(out, "Error al guardar: " + e.getMessage());
        }
    }

    private String valorEn(String[] arr, int i, String def) {
        return (arr != null && i < arr.length) ? arr[i] : def;
    }

    private int parsearInt(String v) {
        if (v == null || v.trim().isEmpty()) return 0;
        try { return Integer.parseInt(v.replaceAll("[^0-9]", "")); }
        catch (Exception e) { return 0; }
    }

    private BigDecimal parsearBD(String v) {
        if (v == null || v.trim().isEmpty()) return BigDecimal.ZERO;
        try { return new BigDecimal(v.replaceAll("[^0-9.]", "")); }
        catch (Exception e) { return BigDecimal.ZERO; }
    }

    private void prepJSON(HttpServletResponse r) { r.setContentType("application/json"); r.setCharacterEncoding("UTF-8"); }
    private void error(PrintWriter out, String msg) { JsonObject e = new JsonObject(); e.addProperty("error", msg); out.write(gson.toJson(e)); }
    private static String defaultStr(String v) { return v != null ? v : ""; }
    private int parsearId(String p, PrintWriter out, HttpServletResponse response) {
        try { return Integer.parseInt(p); }
        catch (NumberFormatException e) { response.setStatus(400); error(out, "ID inválido"); return -1; }
    }
}
