package controller;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import DAO.Conexion;
import DAO.DetallePlanEntrenamientoDAO;
import DAO.DetallePlanNutricionalDAO;
import DAO.PlanEntrenamientoDAO;
import DAO.PlanNutricionalDAO;
import modelo.DetallePlanEntrenamientoModelo;
import modelo.DetallePlanNutricionalModelo;
import modelo.PlanEntrenamientoModelo;
import modelo.PlanNutricionalModelo;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@WebServlet("/GuardarPlanIAServlet")
public class GuardarPlanIAServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(GuardarPlanIAServlet.class.getName());
    private final Gson gson = new Gson();

    // Mapa de nombre de día a número (1=Lunes ... 7=Domingo)
    private static final String[] DIAS_ORDEN = {
        "Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo"
    };

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        try (PrintWriter out = response.getWriter()) {

            int idAlumno = Integer.parseInt(request.getParameter("idAlumno"));
            String nombreAlumno = request.getParameter("nombreAlumno");
            String objetivo      = request.getParameter("objetivo");
            String nivel         = request.getParameter("nivel");

            // Entrenamiento
            String[] idEjercicios = request.getParameterValues("idEjercicio[]");
            String[] diasEj       = request.getParameterValues("diaEjercicio[]");
            String[] series       = request.getParameterValues("series[]");
            String[] repeticiones = request.getParameterValues("repeticiones[]");
            String[] pesos        = request.getParameterValues("peso[]");
            String[] descansos    = request.getParameterValues("descanso[]");

            // Nutrición general
            String calorias      = request.getParameter("calorias");
            String proteinas     = request.getParameter("proteinas");
            String carbohidratos = request.getParameter("carbohidratos");
            String grasas        = request.getParameter("grasas");

            // Plan semanal día por día (JSON)
            // Formato: array de {dia, tipo_dia, desayuno, media_manana, almuerzo, merienda, cena}
            String planSemanalJson = request.getParameter("planSemanalJson");

            Date hoy = new Date(System.currentTimeMillis());
            int idPlanEnt = 0;
            int idPlanNut = 0;

            // Todo se guarda en una sola transacción: o se guardan los planes con todos
            // sus detalles, o no se guarda nada (rollback si algo falla).
            try (Connection con = Conexion.getConnection()) {
                con.setAutoCommit(false);
                try {
                    // Guardar plan entrenamiento
                    if (idEjercicios != null && idEjercicios.length > 0) {
                        // Un alumno debe tener un solo plan de entrenamiento vigente:
                        // se dan de baja los anteriores antes de insertar el nuevo.
                        desactivarPlanesEntrenamiento(con, idAlumno);

                        PlanEntrenamientoModelo planEnt = new PlanEntrenamientoModelo();
                        planEnt.setIdAlumno(idAlumno);
                        planEnt.setNombre("Plan IA — " + nombreAlumno);
                        planEnt.setObjetivo(objetivo);
                        planEnt.setNivel(nivel);
                        planEnt.setFechaCreacion(hoy);
                        planEnt.setFechaAsignacion(hoy);
                        planEnt.setActivo(true);
                        planEnt.setGeneradoPorIa(true);

                        PlanEntrenamientoDAO planEntDAO = new PlanEntrenamientoDAO();
                        if (!planEntDAO.guardar(con, planEnt)) {
                            throw new SQLException("No se pudo guardar el plan de entrenamiento");
                        }
                        idPlanEnt = planEnt.getIdPlanEntrenamiento();
                        DetallePlanEntrenamientoDAO detalleEntDAO = new DetallePlanEntrenamientoDAO();
                        for (int i = 0; i < idEjercicios.length; i++) {
                            DetallePlanEntrenamientoModelo det = new DetallePlanEntrenamientoModelo();
                            det.setIdPlanEntrenamiento(idPlanEnt);
                            // Los valores se acotan a los rangos que admite la base de
                            // datos. Sin esto, una respuesta no numérica de la IA
                            // (por ejemplo "al fallo") hace fallar la restricción
                            // check de la tabla y se pierde el plan entero.
                            det.setIdEjercicio(parsearInt(idEjercicios[i], 0));
                            det.setDiaSemana(acotar(
                                    parsearInt(diasEj != null && i < diasEj.length ? diasEj[i] : "1", 1), 1, 7));
                            det.setSeries(acotar(
                                    parsearInt(series != null && i < series.length ? series[i] : "", 3), 1, 20));
                            det.setRepeticiones(acotar(
                                    parsearInt(repeticiones != null && i < repeticiones.length ? repeticiones[i] : "", 10), 1, 100));
                            det.setPesoSugerido(parsearBD(pesos != null && i < pesos.length ? pesos[i] : "0"));
                            det.setDescansoSegundos(acotar(
                                    parsearInt(descansos != null && i < descansos.length ? descansos[i] : "", 60), 0, 600));
                            det.setOrdenEjecucion(i + 1);
                            if (!detalleEntDAO.guardar(con, det)) {
                                throw new SQLException("No se pudo guardar un ejercicio del plan");
                            }
                        }
                    }

                    // Guardar plan nutricional
                    // Mismo criterio que arriba: un solo plan nutricional vigente por alumno.
                    desactivarPlanesNutricionales(con, idAlumno);

                    PlanNutricionalModelo planNut = new PlanNutricionalModelo();
                    planNut.setIdAlumno(idAlumno);
                    planNut.setNombre("Plan Nutricional IA — " + nombreAlumno);
                    planNut.setObjetivo(objetivo);
                    planNut.setCaloriasDiarias(parsearBD(calorias));
                    planNut.setProteinasDiarias(parsearBD(proteinas));
                    planNut.setCarbosDiarios(parsearBD(carbohidratos));
                    planNut.setGrasasDiarias(parsearBD(grasas));
                    planNut.setFechaCreacion(hoy);
                    planNut.setFechaAsignacion(hoy);
                    planNut.setActivo(true);
                    planNut.setGeneradoPorIa(true);

                    PlanNutricionalDAO planNutDAO = new PlanNutricionalDAO();
                    if (!planNutDAO.guardar(con, planNut)) {
                        throw new SQLException("No se pudo guardar el plan nutricional");
                    }
                    idPlanNut = planNut.getIdPlanNutricional();
                    if (planSemanalJson != null && !planSemanalJson.isEmpty()) {
                        guardarPlanSemanal(con, new DetallePlanNutricionalDAO(), idPlanNut, planSemanalJson);
                    }

                    con.commit();
                    LOG.info("Planes guardados. Entrenamiento ID: " + idPlanEnt + ", nutricional ID: " + idPlanNut);
                } catch (Exception ex) {
                    con.rollback();
                    throw ex;
                }
            }

            // Respuesta
            JsonObject resp = new JsonObject();
            resp.addProperty("success", idPlanEnt > 0 || idPlanNut > 0);
            resp.addProperty("idPlanEntrenamiento", idPlanEnt);
            resp.addProperty("idPlanNutricional",   idPlanNut);
            resp.addProperty("mensaje", "Plan guardado correctamente");
            out.write(gson.toJson(resp));

        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error guardando plan IA", e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            try (PrintWriter out = response.getWriter()) {
                JsonObject err = new JsonObject();
                err.addProperty("success", false);
                err.addProperty("mensaje", "Error al guardar: " + e.getMessage());
                out.write(gson.toJson(err));
            }
        }
    }

    /**
     * Da de baja los planes de entrenamiento que el alumno tenga vigentes.
     *
     * Se ejecuta dentro de la misma transacción, inmediatamente antes de
     * insertar el plan nuevo, de modo que el alumno quede siempre con un
     * único plan de entrenamiento activo. Si la transacción se revierte,
     * estas bajas también se revierten y nada queda a medias.
     *
     * Los planes no se borran: conservan su historial y solo pasan a
     * activo = false, por lo que siguen disponibles para consulta.
     */
    private void desactivarPlanesEntrenamiento(Connection con, int idAlumno) throws SQLException {
        String sql = "UPDATE planes_entrenamiento SET activo = false "
                   + "WHERE id_alumno = ? AND activo = true";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idAlumno);
            int n = ps.executeUpdate();
            if (n > 0) {
                LOG.info("Planes de entrenamiento dados de baja para el alumno "
                        + idAlumno + ": " + n);
            }
        }
    }

    /**
     * Da de baja los planes nutricionales que el alumno tenga vigentes.
     * Mismo criterio que desactivarPlanesEntrenamiento.
     */
    private void desactivarPlanesNutricionales(Connection con, int idAlumno) throws SQLException {
        String sql = "UPDATE planes_nutricionales SET activo = false "
                   + "WHERE id_alumno = ? AND activo = true";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idAlumno);
            int n = ps.executeUpdate();
            if (n > 0) {
                LOG.info("Planes nutricionales dados de baja para el alumno "
                        + idAlumno + ": " + n);
            }
        }
    }

    /**
     * Parsea el JSON del plan semanal enviado desde el frontend y guarda
     * cada comida de cada día con su dia_semana y tipo_dia correspondiente.
     *
     * Formato esperado (array JSON):
     * [{"dia":"Lunes","tipo_dia":"estricto","desayuno":"...","media_manana":"...",
     *   "almuerzo":"...","merienda":"...","cena":"..."}, ...]
     */
    private void guardarPlanSemanal(Connection con, DetallePlanNutricionalDAO dao, int idPlan, String planSemanalJson)
            throws SQLException {
        try {
            org.json.JSONArray dias = new org.json.JSONArray(planSemanalJson);

            for (int i = 0; i < dias.length(); i++) {
                org.json.JSONObject diaObj = dias.getJSONObject(i);
                String nombreDia = diaObj.optString("dia", "");
                String tipoDia   = diaObj.optString("tipo_dia", "estricto");
                int diaSemana    = mapearDiaANumero(nombreDia, i);

                guardarComidaDia(con, dao, idPlan, "DESAYUNO",     diaObj.optString("desayuno", ""),     diaSemana, tipoDia, 1);
                guardarComidaDia(con, dao, idPlan, "MEDIA_MANANA", diaObj.optString("media_manana", ""), diaSemana, tipoDia, 2);
                guardarComidaDia(con, dao, idPlan, "ALMUERZO",     diaObj.optString("almuerzo", ""),     diaSemana, tipoDia, 3);
                guardarComidaDia(con, dao, idPlan, "MERIENDA",     diaObj.optString("merienda", ""),     diaSemana, tipoDia, 4);
                guardarComidaDia(con, dao, idPlan, "CENA",         diaObj.optString("cena", ""),         diaSemana, tipoDia, 5);
            }
        } catch (org.json.JSONException e) {
            throw new SQLException("El plan semanal enviado no es válido: " + e.getMessage(), e);
        }
    }

    private int mapearDiaANumero(String nombreDia, int indiceFallback) {
        for (int i = 0; i < DIAS_ORDEN.length; i++) {
            if (DIAS_ORDEN[i].equalsIgnoreCase(nombreDia)) return i + 1;
        }
        return indiceFallback + 1; // fallback por posición si no coincide el nombre
    }

    private void guardarComidaDia(Connection con, DetallePlanNutricionalDAO dao, int idPlan, String comida,
                                  String descripcion, int diaSemana, String tipoDia, int orden) throws SQLException {
        if (descripcion == null || descripcion.trim().isEmpty()) return;

        DetallePlanNutricionalModelo d = new DetallePlanNutricionalModelo();
        d.setIdPlanNutricional(idPlan);
        d.setIdAlimento(null);
        d.setComida(comida);
        d.setDescripcion(descripcion);
        d.setCantidad(BigDecimal.ONE);
        d.setCaloriasParcial(BigDecimal.ZERO);
        d.setOrdenComida(orden);
        d.setDiaSemana(diaSemana);
        d.setTipoDia(tipoDia);
        if (!dao.guardar(con, d)) {
            throw new SQLException("No se pudo guardar la comida " + comida + " del día " + diaSemana);
        }
    }

    /** Deja el valor dentro del rango admitido, avisando en el log si lo corrige. */
    private int acotar(int valor, int minimo, int maximo) {
        if (valor < minimo) {
            LOG.warning("Valor " + valor + " por debajo del mínimo admitido ("
                      + minimo + "). Se ajusta a " + minimo + ".");
            return minimo;
        }
        if (valor > maximo) {
            LOG.warning("Valor " + valor + " por encima del máximo admitido ("
                      + maximo + "). Se ajusta a " + maximo + ".");
            return maximo;
        }
        return valor;
    }

    private static final Pattern ENTERO  = Pattern.compile("\\d+");
    private static final Pattern DECIMAL = Pattern.compile("\\d+(?:[.,]\\d+)?");

    /**
     * Toma el primer número entero que aparezca en el texto.
     *
     * La inteligencia artificial no siempre devuelve un número limpio: puede
     * responder "10-12", "12 repeticiones" o directamente "al fallo". Tomar el
     * primer número resuelve los dos primeros casos; cuando no hay ningún
     * dígito se aplica el valor por defecto indicado.
     *
     * La versión anterior borraba todo lo que no fuera dígito, de modo que
     * "10-12" se convertía en 1012 y "al fallo" en 0. El 0 hacía fallar la
     * restricción de la base de datos y se perdía el plan completo.
     */
    private int parsearInt(String v, int porDefecto) {
        if (v == null) return porDefecto;
        Matcher m = ENTERO.matcher(v);
        if (!m.find()) {
            LOG.warning("Valor no numérico recibido de la IA: \"" + v
                      + "\". Se aplica el valor por defecto " + porDefecto + ".");
            return porDefecto;
        }
        try {
            return Integer.parseInt(m.group());
        } catch (NumberFormatException e) {
            return porDefecto;
        }
    }

    /** Igual que parsearInt, pero para valores con decimales (el peso sugerido). */
    private BigDecimal parsearBD(String v) {
        if (v == null) return BigDecimal.ZERO;
        Matcher m = DECIMAL.matcher(v);
        if (!m.find()) return BigDecimal.ZERO;
        try {
            return new BigDecimal(m.group().replace(',', '.'));
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }
}
