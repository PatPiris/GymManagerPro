package controller;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import DAO.AlumnoDAO;
import DAO.Conexion;
import DAO.DetallePlanEntrenamientoDAO;
import DAO.EjercicioDAO;
import DAO.PlanEntrenamientoDAO;
import modelo.AlumnoModelo;
import modelo.DetallePlanEntrenamientoModelo;
import modelo.EjercicioModelo;
import modelo.PlanEntrenamientoModelo;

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

@WebServlet("/PlanEntrenamientoServlet")
public class PlanEntrenamientoServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(PlanEntrenamientoServlet.class.getName());
    private final PlanEntrenamientoDAO        planDAO    = new PlanEntrenamientoDAO();
    private final DetallePlanEntrenamientoDAO detalleDAO = new DetallePlanEntrenamientoDAO();
    private final AlumnoDAO                   alumnoDAO  = new AlumnoDAO();
    private final EjercicioDAO                ejDAO      = new EjercicioDAO();
    private final Gson                        gson       = new Gson();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        prepJSON(response);
        String action = defaultStr(request.getParameter("action"));
        try (PrintWriter out = response.getWriter()) {
            switch (action) {
                case "listar":  listar(out);                        break;
                case "detalle": detalle(out, request, response);    break;
                case "eliminar":eliminar(out, request, response);   break;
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

    // LISTAR (optimizado: usa JOIN del DAO, sin findById en loop)

    private void listar(PrintWriter out) {
        try {
            List<PlanEntrenamientoModelo> planes = planDAO.listarActivos();
            List<JsonObject> result = new ArrayList<>();
            for (PlanEntrenamientoModelo p : planes) {
                JsonObject obj = new JsonObject();
                obj.addProperty("idPlanEntrenamiento", p.getIdPlanEntrenamiento());
                obj.addProperty("idAlumno",            p.getIdAlumno());
                obj.addProperty("nombre",              p.getNombre());
                obj.addProperty("objetivo",            p.getObjetivo());
                obj.addProperty("nivel",               p.getNivel());
                obj.addProperty("fechaAsignacion",     p.getFechaAsignacion() != null ? p.getFechaAsignacion().toString() : "");
                obj.addProperty("generadoPorIa",       p.isGeneradoPorIa());
                String nombreAlumno = (p.getNombreAlumnoJoin() != null)
                        ? p.getNombreAlumnoJoin() + " " + p.getApellidoAlumnoJoin()
                        : "Alumno #" + p.getIdAlumno();
                obj.addProperty("nombreAlumno", nombreAlumno);
                result.add(obj);
            }
            out.write(gson.toJson(result));
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error listando planes", e);
            out.write("[]");
        }
    }

    private void detalle(PrintWriter out, HttpServletRequest request, HttpServletResponse response) {
        int id = parsearId(request.getParameter("id"), out, response);
        if (id == -1) return;
        try {
            List<DetallePlanEntrenamientoModelo> detalles = detalleDAO.listarPorPlan(id);
            List<JsonObject> result = new ArrayList<>();
            for (DetallePlanEntrenamientoModelo d : detalles) {
                JsonObject obj = new JsonObject();
                obj.addProperty("idDetalle",            d.getIdDetalle());
                obj.addProperty("idPlanEntrenamiento",  d.getIdPlanEntrenamiento());
                obj.addProperty("idEjercicio",          d.getIdEjercicio());
                obj.addProperty("diaSemana",            d.getDiaSemana());
                obj.addProperty("series",               d.getSeries());
                obj.addProperty("repeticiones",         d.getRepeticiones());
                obj.addProperty("pesoSugerido",         d.getPesoSugerido() != null ? d.getPesoSugerido().toPlainString() : "0");
                obj.addProperty("descansoSegundos",     d.getDescansoSegundos());
                obj.addProperty("ordenEjecucion",       d.getOrdenEjecucion());
                EjercicioModelo ej = ejDAO.findById(d.getIdEjercicio());
                obj.addProperty("nombreEjercicio", ej != null ? ej.getNombre() : "Ejercicio #" + d.getIdEjercicio());
                result.add(obj);
            }
            out.write(gson.toJson(result));
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error obteniendo detalle plan ID: " + id, e);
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
            LOG.log(Level.SEVERE, "Error eliminando plan ID: " + id, e);
            error(out, "Error al eliminar");
        }
    }

    // GUARDAR EDICIÓN

    private void guardarEditado(PrintWriter out, HttpServletRequest request, HttpServletResponse response) {
        try {
            int idPlan = Integer.parseInt(request.getParameter("idPlan"));

            PlanEntrenamientoModelo plan = planDAO.findById(idPlan);
            if (plan == null) {
                response.setStatus(404);
                error(out, "Plan no encontrado");
                return;
            }

            String nombre   = request.getParameter("nombre");
            String objetivo = request.getParameter("objetivo");
            String nivel    = request.getParameter("nivel");
            if (nombre   != null && !nombre.isEmpty())   plan.setNombre(nombre);
            if (objetivo != null && !objetivo.isEmpty()) plan.setObjetivo(objetivo);
            if (nivel    != null && !nivel.isEmpty())    plan.setNivel(nivel);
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

                    String[] idDetalles   = request.getParameterValues("idDetalle[]");
                    String[] idEjercicios = request.getParameterValues("idEjercicio[]");
                    String[] diasSemana   = request.getParameterValues("diaSemana[]");
                    String[] series       = request.getParameterValues("series[]");
                    String[] repeticiones = request.getParameterValues("repeticiones[]");
                    String[] pesos        = request.getParameterValues("peso[]");
                    String[] descansos    = request.getParameterValues("descanso[]");

                    if (idEjercicios != null) {
                        for (int i = 0; i < idEjercicios.length; i++) {
                            DetallePlanEntrenamientoModelo det = new DetallePlanEntrenamientoModelo();
                            det.setIdPlanEntrenamiento(idPlan);
                            det.setIdEjercicio(parsearInt(idEjercicios[i]));
                            det.setDiaSemana(parsearInt(valorEn(diasSemana, i, "1")));
                            det.setSeries(parsearInt(valorEn(series, i, "0")));
                            det.setRepeticiones(parsearInt(valorEn(repeticiones, i, "0")));
                            det.setPesoSugerido(parsearBD(valorEn(pesos, i, "0")));
                            det.setDescansoSegundos(parsearInt(valorEn(descansos, i, "0")));
                            det.setOrdenEjecucion(i + 1);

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
            resp.addProperty("mensaje", "Plan de entrenamiento actualizado correctamente");
            out.write(gson.toJson(resp));
            LOG.info("Plan entrenamiento editado ID: " + idPlan);

        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error guardando edición del plan entrenamiento", e);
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
