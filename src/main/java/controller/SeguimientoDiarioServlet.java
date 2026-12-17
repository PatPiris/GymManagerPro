package controller;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import DAO.SeguimientoDiarioDAO;
import DAO.SeguimientoDiarioDAO.Item;
import DAO.SeguimientoDiarioDAO.PlanRef;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Seguimiento diario automatico del alumno.
 *   GET  ?action=listar&id_alumno=X[&fecha=yyyy-MM-dd] -> ejercicios y comidas del dia + checks + resumen semanal
 *   POST action=marcar (id_alumno, tipo, id_detalle, fecha, cumplido) -> da / quita el check
 *
 * Quien puede marcar: ADMIN, ENTRENADOR y el propio ALUMNO (solo hoy y ayer).
 * RECEPCION solo puede ver.
 */
@WebServlet("/SeguimientoDiarioServlet")
public class SeguimientoDiarioServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(SeguimientoDiarioServlet.class.getName());
    private static final ZoneId ZONA = ZoneId.of("America/Asuncion");
    private static final String[] DIAS = {"", "Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo"};
    /** Dias hacia atras que el propio alumno puede marcar (0 = hoy, 1 = ayer). */
    private static final int DIAS_ATRAS_ALUMNO = 1;

    private final SeguimientoDiarioDAO dao  = new SeguimientoDiarioDAO();
    private final Gson                 gson = new Gson();

    // GET

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        prepararRespuestaJSON(response);
        String action = defaultStr(request.getParameter("action"));
        try (PrintWriter out = response.getWriter()) {
            if ("listar".equals(action)) {
                listar(out, request, response);
            } else {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                escribirError(out, "Acción no válida: " + action);
            }
        }
    }

    // POST

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        request.setCharacterEncoding("UTF-8");
        prepararRespuestaJSON(response);
        String action = defaultStr(request.getParameter("action"));
        try (PrintWriter out = response.getWriter()) {
            if ("marcar".equals(action)) {
                marcar(out, request, response);
            } else {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                escribirError(out, "Acción POST no válida: " + action);
            }
        }
    }

    // LISTAR (lista del dia)

    private void listar(PrintWriter out, HttpServletRequest request, HttpServletResponse response) {
        int idAlumno = parsearEntero(request.getParameter("id_alumno"));
        if (idAlumno <= 0) { responderError(out, response, 400, "Alumno inválido"); return; }
        if (!puedeVer(request, idAlumno)) { responderError(out, response, 403, "No tiene permisos para ver este seguimiento"); return; }

        LocalDate hoy = LocalDate.now(ZONA);
        LocalDate fecha = parsearFecha(request.getParameter("fecha"), hoy);
        if (fecha == null) { responderError(out, response, 400, "Fecha inválida"); return; }

        try {
            int dia = fecha.getDayOfWeek().getValue();
            JsonObject json = new JsonObject();
            json.addProperty("fecha", fecha.toString());
            json.addProperty("hoy", hoy.toString());
            json.addProperty("diaSemana", dia);
            json.addProperty("diaNombre", DIAS[dia]);
            json.addProperty("esFuturo", fecha.isAfter(hoy));
            json.addProperty("puedeMarcar", puedeMarcar(request, idAlumno, fecha, hoy));

            JsonObject semana = new JsonObject();
            json.add("entrenamiento", bloque(SeguimientoDiarioDAO.ENTRENAMIENTO, idAlumno, dia, fecha, hoy, semana));
            json.add("nutricion",     bloque(SeguimientoDiarioDAO.NUTRICION,     idAlumno, dia, fecha, hoy, semana));
            json.add("semana", semana);

            out.write(gson.toJson(json));
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error armando seguimiento del alumno " + idAlumno, e);
            Throwable causa = e.getCause() != null ? e.getCause() : e;
            responderError(out, response, 500, "Error al cargar el seguimiento: " + causa.getMessage());
        }
    }

    private JsonObject bloque(String tipo, int idAlumno, int dia, LocalDate fecha, LocalDate hoy, JsonObject semana)
            throws SQLException {
        JsonObject b = new JsonObject();
        JsonArray items = new JsonArray();
        int cumplidos = 0;

        PlanRef plan = dao.planParaFecha(tipo, idAlumno, fecha);
        JsonObject resumenSemana = new JsonObject();
        resumenSemana.addProperty("cumplidos", 0);
        resumenSemana.addProperty("total", 0);

        if (plan == null) {
            // Todavia no habia plan asignado en esa fecha: ¿empieza mas adelante o nunca tuvo?
            LocalDate inicio = dao.inicioPrimerPlan(tipo, idAlumno);
            if (inicio == null) {
                b.add("plan", null);
            } else {
                JsonObject p = new JsonObject();
                p.addProperty("estado", "SIN_INICIAR");
                p.addProperty("nombre", "");
                p.addProperty("desde", inicio.toString());
                b.add("plan", p);
            }
        } else {
            JsonObject p = new JsonObject();
            p.addProperty("id", plan.id);
            p.addProperty("nombre", defaultStr(plan.nombre));
            p.addProperty("desde", plan.desde.toString());
            p.addProperty("hasta", plan.hasta.toString());
            p.addProperty("estado", plan.vencido ? "VENCIDO" : "VIGENTE");
            b.add("plan", p);

            if (!plan.vencido) {
                List<Item> lista = dao.itemsDelDia(tipo, plan.id, idAlumno, dia, fecha);
                for (Item it : lista) {
                    JsonObject o = new JsonObject();
                    o.addProperty("idDetalle",  it.idDetalle);
                    o.addProperty("titulo",     defaultStr(it.titulo));
                    o.addProperty("detalle",    defaultStr(it.detalle));
                    o.addProperty("extra",      defaultStr(it.extra));
                    o.addProperty("cumplido",   it.cumplido);
                    o.addProperty("marcadoPor", defaultStr(it.marcadoPor));
                    o.addProperty("marcadoRol", defaultStr(it.marcadoRol));
                    items.add(o);
                    if (it.cumplido) cumplidos++;
                }

                // Resumen de la semana: solo dias dentro de la vigencia del plan y hasta hoy como maximo
                LocalDate ini = fecha.with(DayOfWeek.MONDAY);
                LocalDate fin = ini.plusDays(6);
                if (fin.isAfter(hoy)) fin = hoy;
                if (fin.isAfter(plan.hasta)) fin = plan.hasta;
                if (ini.isBefore(plan.desde)) ini = plan.desde;
                if (!fin.isBefore(ini)) {
                    Map<Integer, Integer> plan7 = dao.planificadosPorDia(tipo, plan.id);
                    int total = 0;
                    for (LocalDate d = ini; !d.isAfter(fin); d = d.plusDays(1)) {
                        total += plan7.getOrDefault(d.getDayOfWeek().getValue(), 0) + plan7.getOrDefault(0, 0);
                    }
                    resumenSemana.addProperty("cumplidos", dao.contarCumplidos(tipo, idAlumno, plan.id, ini, fin));
                    resumenSemana.addProperty("total", total);
                }
            }
        }
        b.add("items", items);
        b.addProperty("cumplidos", cumplidos);
        b.addProperty("total", items.size());
        semana.add(SeguimientoDiarioDAO.ENTRENAMIENTO.equals(tipo) ? "entrenamiento" : "nutricion", resumenSemana);
        return b;
    }

    // MARCAR

    private void marcar(PrintWriter out, HttpServletRequest request, HttpServletResponse response) {
        int idAlumno  = parsearEntero(request.getParameter("id_alumno"));
        int idDetalle = parsearEntero(request.getParameter("id_detalle"));
        String tipo   = defaultStr(request.getParameter("tipo"));
        if (idAlumno <= 0 || idDetalle <= 0
                || (!SeguimientoDiarioDAO.ENTRENAMIENTO.equals(tipo) && !SeguimientoDiarioDAO.NUTRICION.equals(tipo))) {
            responderError(out, response, 400, "Datos inválidos");
            return;
        }

        LocalDate hoy = LocalDate.now(ZONA);
        LocalDate fecha = parsearFecha(request.getParameter("fecha"), hoy);
        if (fecha == null) { responderError(out, response, 400, "Fecha inválida"); return; }

        if (!puedeMarcar(request, idAlumno, fecha, hoy)) {
            responderError(out, response, 403, "No tiene permisos para marcar en esta fecha");
            return;
        }
        PlanRef plan;
        try {
            plan = dao.planParaFecha(tipo, idAlumno, fecha);
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error buscando el plan vigente para marcar", e);
            responderError(out, response, 500, "Error al guardar: " + e.getMessage());
            return;
        }
        if (plan == null || plan.vencido) {
            responderError(out, response, 400, "No hay un plan vigente para esa fecha");
            return;
        }
        if (!dao.itemValido(tipo, idDetalle, idAlumno, fecha.getDayOfWeek().getValue(), plan.id)) {
            responderError(out, response, 400, "El ítem no corresponde al plan vigente del alumno para ese día");
            return;
        }

        boolean cumplido = !"false".equalsIgnoreCase(defaultStr(request.getParameter("cumplido")));
        boolean ok = dao.marcar(tipo, idDetalle, idAlumno, fecha, cumplido, usuario(request), rol(request));

        JsonObject json = new JsonObject();
        json.addProperty("success", ok);
        json.addProperty("mensaje", ok ? "Guardado" : "No se pudo guardar");
        out.write(gson.toJson(json));
    }

    // Permisos

    private boolean puedeVer(HttpServletRequest request, int idAlumno) {
        String rol = rol(request);
        if ("ADMIN".equals(rol) || "ENTRENADOR".equals(rol) || "RECEPCION".equals(rol)) return true;
        return "ALUMNO".equals(rol) && idAlumnoSesion(request) == idAlumno;
    }

    private boolean puedeMarcar(HttpServletRequest request, int idAlumno, LocalDate fecha, LocalDate hoy) {
        if (fecha.isAfter(hoy)) return false;                       // no se puede marcar el futuro
        String rol = rol(request);
        if ("ADMIN".equals(rol) || "ENTRENADOR".equals(rol)) return true;
        if ("ALUMNO".equals(rol) && idAlumnoSesion(request) == idAlumno) {
            return !fecha.isBefore(hoy.minusDays(DIAS_ATRAS_ALUMNO));
        }
        return false;                                               // RECEPCION: solo ver
    }

    private int idAlumnoSesion(HttpServletRequest request) {
        HttpSession s = request.getSession(false);
        if (s == null) return -1;
        Object v = s.getAttribute("idAlumno");
        return v == null ? -1 : parsearEntero(String.valueOf(v));
    }

    private String rol(HttpServletRequest request) {
        HttpSession s = request.getSession(false);
        Object r = s != null ? s.getAttribute("rol") : null;
        return r != null ? String.valueOf(r) : "";
    }

    private String usuario(HttpServletRequest request) {
        HttpSession s = request.getSession(false);
        // Si marca el propio alumno, se guarda su nombre (en la sesion el "username" es su documento)
        if (s != null && "ALUMNO".equals(s.getAttribute("rol"))) {
            String nom = String.valueOf(s.getAttribute("nombre") == null ? "" : s.getAttribute("nombre")).trim();
            String ape = String.valueOf(s.getAttribute("apellido") == null ? "" : s.getAttribute("apellido")).trim();
            String completo = (nom + " " + ape).trim();
            if (!completo.isEmpty()) return completo;
        }
        Object u = s != null ? s.getAttribute("username") : null;
        return u != null ? String.valueOf(u) : "Desconocido";
    }

    // Utilidades

    private LocalDate parsearFecha(String valor, LocalDate porDefecto) {
        if (valor == null || valor.trim().isEmpty()) return porDefecto;
        try { return LocalDate.parse(valor.trim()); }
        catch (DateTimeParseException e) { return null; }
    }

    private int parsearEntero(String valor) {
        try { return Integer.parseInt(valor == null ? "" : valor.trim()); }
        catch (NumberFormatException e) { return -1; }
    }

    private void responderError(PrintWriter out, HttpServletResponse response, int status, String mensaje) {
        response.setStatus(status);
        escribirError(out, mensaje);
    }

    private void prepararRespuestaJSON(HttpServletResponse response) {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
    }

    private void escribirError(PrintWriter out, String mensaje) {
        JsonObject error = new JsonObject();
        error.addProperty("error", mensaje);
        out.write(gson.toJson(error));
    }

    private static String defaultStr(String value) {
        return value != null ? value : "";
    }
}
