package controller;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import DAO.AuditoriaDAO;
import DAO.AlumnoDAO;
import DAO.LicenciaDAO;
import DAO.EjercicioDAO;
import DAO.PlanEntrenamientoDAO;
import DAO.DetallePlanEntrenamientoDAO;
import DAO.PlanNutricionalDAO;
import DAO.DetallePlanNutricionalDAO;
import ia.MotorIA;
import ia.MotorIA.DiaRutina;
import ia.MotorIA.EjercicioPlan;
import ia.MotorIA.PlanGenerado;
import modelo.AlumnoModelo;
import modelo.DetallePlanEntrenamientoModelo;
import modelo.DetallePlanNutricionalModelo;
import modelo.EjercicioModelo;
import modelo.PlanEntrenamientoModelo;
import modelo.PlanNutricionalModelo;
import modelo.PlanSemanalModelo;
import util.GeneradorQR;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

@WebServlet("/AlumnoServlet")
public class AlumnoServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(AlumnoServlet.class.getName());

    private static final String[] DIAS_ORDEN = {
        "Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo"
    };

    private final AlumnoDAO    alumnoDAO    = new AlumnoDAO();
    private final EjercicioDAO ejercicioDAO = new EjercicioDAO();
    private final MotorIA      motorIA      = new MotorIA();
    private final Gson         gson         = new Gson();

    // GET

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        prepararRespuestaJSON(response);
        String action = defaultStr(request.getParameter("action"));
        if (action.isEmpty()) action = defaultStr(request.getParameter("accion"));
        LOG.info("GET action: " + action);

        try (PrintWriter out = response.getWriter()) {
            switch (action) {
                case "listar":
                case "list":
                    listarAlumnos(out);
                    break;
                case "contar":
                    contarAlumnos(out);
                    break;
                case "buscar":
                case "obtener":
                    buscarAlumno(out, request, response);
                    break;
                case "eliminar":
                case "delete":
                    eliminarAlumno(out, request, response);
                    break;
                case "generar-plan-entrenamiento":
                case "generar-plan-nutricional":
                    generarPlan(out, request, response);
                    break;
                case "regenerar-qr":
                    regenerarQr(out, request, response);
                    break;
                default:
                    response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                    escribirError(out, "Acción no válida: " + action);
            }
        }
    }

    // POST

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        prepararRespuestaJSON(response);
        String action = defaultStr(request.getParameter("action"));
        if (action.isEmpty()) action = defaultStr(request.getParameter("accion"));
        LOG.info("POST action: " + action);

        try (PrintWriter out = response.getWriter()) {
            switch (action) {
                case "guardar":
                case "insertar":
                case "actualizar":
                case "save":
                    guardarAlumno(out, request, response);
                    break;
                default:
                    response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                    escribirError(out, "Acción POST no válida: " + action);
            }
        }
    }

    // LISTAR

    private void listarAlumnos(PrintWriter out) {
        try {
            List<AlumnoModelo> alumnos = alumnoDAO.listar();
            JsonArray array = new JsonArray();
            for (AlumnoModelo a : alumnos) array.add(alumnoToJson(a));
            out.write(gson.toJson(array));
            LOG.info("Alumnos listados: " + alumnos.size());
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error listando alumnos", e);
            escribirError(out, "Error al cargar alumnos");
        }
    }

    // CONTAR

    private void contarAlumnos(PrintWriter out) {
        try {
            int total = alumnoDAO.contarActivos();
            JsonObject json = new JsonObject();
            json.addProperty("total", total);
            out.write(gson.toJson(json));
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error contando alumnos", e);
            escribirError(out, "Error al contar alumnos");
        }
    }

    // BUSCAR

    private void buscarAlumno(PrintWriter out, HttpServletRequest request,
                              HttpServletResponse response) {
        String idParam = request.getParameter("id");
        if (idParam == null) idParam = request.getParameter("id_alumno");

        int id = parsearId(idParam, out, response);
        if (id == -1) return;

        try {
            AlumnoModelo a = alumnoDAO.findById(id);
            if (a == null) {
                response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                escribirError(out, "Alumno no encontrado");
                return;
            }
            out.write(gson.toJson(alumnoToJsonCompleto(a)));
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error buscando alumno ID: " + id, e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            escribirError(out, "Error al buscar alumno");
        }
    }

    // GUARDAR (INSERT + UPDATE)

    private void guardarAlumno(PrintWriter out, HttpServletRequest request,
                               HttpServletResponse response) {
        try {
            String idParam = request.getParameter("id");
            if (idParam == null || idParam.isEmpty())
                idParam = request.getParameter("id_alumno");

            boolean esNuevo = (idParam == null || idParam.isEmpty()
                    || idParam.equals("null") || idParam.equals("0"));

            // Licencia: la versión de demostración limita la cantidad de alumnos activos
            if (esNuevo) {
                LicenciaDAO licenciaDAO = new LicenciaDAO();
                int limite = licenciaDAO.obtener().limiteAlumnos();
                if (limite >= 0 && licenciaDAO.contarAlumnosActivos() >= limite) {
                    response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                    escribirError(out, "La versión de demostración permite hasta " + limite
                            + " alumnos activos. Active una licencia completa en Parámetros generales > Licencia.");
                    return;
                }
            }

            AlumnoModelo a = new AlumnoModelo();

            a.setNombre(request.getParameter("nombre"));
            a.setApellido(request.getParameter("apellido"));
            a.setDocumento(request.getParameter("documento"));
            a.setEmail(request.getParameter("email"));
            a.setTelefono(request.getParameter("telefono"));
            a.setDireccion(request.getParameter("direccion"));
            a.setContactoEmergenciaNombre(request.getParameter("contacto_emergencia_nombre") != null
                    ? request.getParameter("contacto_emergencia_nombre")
                    : request.getParameter("contactoEmergenciaNombre"));
            a.setContactoEmergenciaTelefono(request.getParameter("contacto_emergencia_telefono") != null
                    ? request.getParameter("contacto_emergencia_telefono")
                    : request.getParameter("contactoEmergenciaTelefono"));
            a.setObjetivo(request.getParameter("objetivo"));
            a.setNivel(request.getParameter("nivel"));
            a.setRestriccionesMedicas(request.getParameter("restricciones_medicas") != null
                    ? request.getParameter("restricciones_medicas")
                    : request.getParameter("restriccionesMedicas"));
            a.setRestriccionesAlimentarias(request.getParameter("restricciones_alimentarias") != null
                    ? request.getParameter("restricciones_alimentarias")
                    : request.getParameter("restriccionesAlimentarias"));
            a.setObservaciones(request.getParameter("observaciones"));

            String activoParam = request.getParameter("activo");
            if (activoParam == null) {
                a.setActivo(esNuevo ? true : null);
            } else {
                a.setActivo("true".equals(activoParam) || "on".equals(activoParam));
            }

            String pesoStr   = request.getParameter("peso");
            String alturaStr = request.getParameter("altura");
            String diasStr   = request.getParameter("dias_disponibles") != null
                    ? request.getParameter("dias_disponibles")
                    : request.getParameter("diasDisponibles");
            String fechaNacStr = request.getParameter("fecha_nacimiento") != null
                    ? request.getParameter("fecha_nacimiento")
                    : request.getParameter("fechaNacimiento");
            String fechaIngStr = request.getParameter("fecha_ingreso") != null
                    ? request.getParameter("fecha_ingreso")
                    : request.getParameter("fechaIngreso");

            if (pesoStr     != null && !pesoStr.isEmpty())     a.setPeso(Double.parseDouble(pesoStr));
            if (alturaStr   != null && !alturaStr.isEmpty())   a.setAltura(Double.parseDouble(alturaStr));
            if (diasStr     != null && !diasStr.isEmpty())     a.setDiasDisponibles(Integer.parseInt(diasStr));
            if (fechaNacStr != null && !fechaNacStr.isEmpty()) a.setFechaNacimiento(java.sql.Date.valueOf(fechaNacStr));
            if (fechaIngStr != null && !fechaIngStr.isEmpty()) a.setFechaIngreso(java.sql.Date.valueOf(fechaIngStr));

            JsonObject json = new JsonObject();

            if (esNuevo) {
                if (a.getFechaIngreso() == null)
                    a.setFechaIngreso(new java.sql.Date(System.currentTimeMillis()));
                if (a.getActivo() == null) a.setActivo(true);

                boolean ok = alumnoDAO.guardar(a);
                if (ok) AuditoriaDAO.registrar(request, "alumnos", "CREAR", a.getIdAlumno(),
                        "Alumno creado: " + a.getNombre() + " " + a.getApellido());
                json.addProperty("success", ok);
                if (ok) {
                    json.addProperty("idAlumno", a.getIdAlumno());
                    json.addProperty("mensaje", "Alumno creado correctamente");

                    // Generación automática del QR al crear el alumno
                    generarYAsignarQr(a.getIdAlumno(), json);

                } else {
                    json.addProperty("mensaje", "No se pudo crear el alumno");
                }
                LOG.info("Alumno creado ID: " + a.getIdAlumno());

            } else {
                a.setIdAlumno(Integer.parseInt(idParam));
                AlumnoModelo existente = alumnoDAO.findById(a.getIdAlumno());
                if (existente != null) {
                    if (a.getFechaIngreso() == null) a.setFechaIngreso(existente.getFechaIngreso());
                    if (a.getActivo()       == null) a.setActivo(existente.getActivo());
                }

                boolean ok = alumnoDAO.actualizar(a);
                if (ok) AuditoriaDAO.registrar(request, "alumnos", "EDITAR", a.getIdAlumno(),
                        "Alumno editado: " + a.getNombre() + " " + a.getApellido());
                json.addProperty("success", ok);
                json.addProperty("mensaje", ok ? "Alumno actualizado correctamente" : "No se pudo actualizar");
                LOG.info("Alumno actualizado ID: " + a.getIdAlumno());
            }

            out.write(gson.toJson(json));

        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error guardando alumno", e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            escribirError(out, "Error al guardar alumno: " + e.getMessage());
        }
    }

    // GENERAR Y ASIGNAR QR (alta de alumno)

    /**
     * Genera el token único del alumno recién creado, lo persiste, y
     * agrega al JSON de respuesta la URL desde donde el frontend puede
     * pedir la imagen del QR (QRServlet).
     *
     * No lanza excepción hacia afuera: si falla la generación del QR,
     * el alumno igual queda creado (el QR se puede regenerar después
     * con la acción "regenerar-qr").
     */
    private void generarYAsignarQr(int idAlumno, JsonObject json) {
        try {
            String token = GeneradorQR.generarToken();
            boolean guardado = alumnoDAO.guardarQrToken(idAlumno, token);
            if (guardado) {
                json.addProperty("qrGenerado", true);
                json.addProperty("qrUrl", "QRServlet?id_alumno=" + idAlumno);
                LOG.info("QR generado para alumno ID: " + idAlumno);
            } else {
                json.addProperty("qrGenerado", false);
                LOG.warning("No se pudo guardar el qr_token para alumno ID: " + idAlumno);
            }
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error generando QR para alumno ID: " + idAlumno, e);
            json.addProperty("qrGenerado", false);
        }
    }

    // REGENERAR QR (por si se pierde o hay que rotarlo)

    private void regenerarQr(PrintWriter out, HttpServletRequest request,
                             HttpServletResponse response) {
        String idParam = request.getParameter("id");
        if (idParam == null) idParam = request.getParameter("id_alumno");

        int idAlumno = parsearId(idParam, out, response);
        if (idAlumno == -1) return;

        try {
            AlumnoModelo alumno = alumnoDAO.findById(idAlumno);
            if (alumno == null) {
                response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                escribirError(out, "Alumno no encontrado");
                return;
            }

            String nuevoToken = GeneradorQR.generarToken();
            boolean ok = alumnoDAO.guardarQrToken(idAlumno, nuevoToken);

            JsonObject json = new JsonObject();
            json.addProperty("success", ok);
            json.addProperty("mensaje", ok ? "QR regenerado correctamente" : "No se pudo regenerar el QR");
            if (ok) json.addProperty("qrUrl", "QRServlet?id_alumno=" + idAlumno);
            out.write(gson.toJson(json));

        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error regenerando QR para alumno ID: " + idAlumno, e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            escribirError(out, "Error al regenerar QR");
        }
    }

    // ELIMINAR (baja lógica)

    private void eliminarAlumno(PrintWriter out, HttpServletRequest request,
                                HttpServletResponse response) {
        String idParam = request.getParameter("id");
        if (idParam == null) idParam = request.getParameter("id_alumno");

        int id = parsearId(idParam, out, response);
        if (id == -1) return;

        try {
            boolean ok = alumnoDAO.eliminarLogico(id);
            if (ok) AuditoriaDAO.registrar(request, "alumnos", "ELIMINAR", id, "Alumno dado de baja (baja lógica)");
            JsonObject json = new JsonObject();
            json.addProperty("success", ok);
            json.addProperty("mensaje", ok ? "Alumno eliminado correctamente" : "No se pudo eliminar");
            out.write(gson.toJson(json));
            LOG.info("Alumno eliminado (lógico) ID: " + id);
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error eliminando alumno ID: " + id, e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            escribirError(out, "Error al eliminar alumno");
        }
    }

    // GENERAR PLAN IA

    private void generarPlan(PrintWriter out, HttpServletRequest request,
                             HttpServletResponse response) {
        String idParam = request.getParameter("id");
        if (idParam == null) idParam = request.getParameter("id_alumno");

        int idAlumno = parsearId(idParam, out, response);
        if (idAlumno == -1) return;

        try {
            AlumnoModelo alumno = alumnoDAO.findById(idAlumno);
            if (alumno == null) {
                response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                escribirError(out, "Alumno no encontrado");
                return;
            }

            List<EjercicioModelo> ejercicios = ejercicioDAO.listarActivos();
            PlanGenerado plan = motorIA.generarPlan(alumno, ejercicios);

            JsonObject respuesta = construirRespuestaPlan(plan);

            String action = request.getParameter("action");
            if ("generar-plan-entrenamiento".equals(action)) {
                guardarPlanEntrenamiento(plan, idAlumno);
            } else if ("generar-plan-nutricional".equals(action)) {
                int fallidas = guardarPlanNutricional(plan, idAlumno);
                if (fallidas != 0) {
                    respuesta.addProperty("advertencia", "El plan nutricional no se guardó completo ("
                            + (fallidas < 0 ? "error al guardar" : fallidas + " comidas sin guardar")
                            + "). Revisá el log del servidor.");
                }
            }
            out.write(gson.toJson(respuesta));

            LOG.info("Plan IA generado para alumno ID: " + idAlumno);

        } catch (MotorIA.MotorIAException e) {
            LOG.log(Level.SEVERE, "Error MotorIA", e);
            response.setStatus(HttpServletResponse.SC_BAD_GATEWAY);
            escribirError(out, "Error IA: " + e.getMessage());
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error generando plan", e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            escribirError(out, "Error interno del servidor");
        }
    }

    // GUARDAR PLAN ENTRENAMIENTO

    private void guardarPlanEntrenamiento(PlanGenerado plan, int idAlumno) {
        try {
            PlanEntrenamientoDAO         planDAO    = new PlanEntrenamientoDAO();
            DetallePlanEntrenamientoDAO  detalleDAO = new DetallePlanEntrenamientoDAO();

            PlanEntrenamientoModelo modelo = new PlanEntrenamientoModelo();
            modelo.setIdAlumno(idAlumno);
            modelo.setNombre("Plan Entrenamiento IA — " + plan.getAlumno());
            modelo.setObjetivo(plan.getObjetivo());
            modelo.setNivel(plan.getNivel());
            modelo.setFechaAsignacion(new java.sql.Date(System.currentTimeMillis()));
            modelo.setActivo(true);
            modelo.setGeneradoPorIa(true);

            if (planDAO.guardar(modelo)) {
                int orden = 1;
                for (DiaRutina dia : plan.getRutina()) {
                    for (EjercicioPlan ej : dia.getEjercicios()) {
                        DetallePlanEntrenamientoModelo det = new DetallePlanEntrenamientoModelo();
                        det.setIdPlanEntrenamiento(modelo.getIdPlanEntrenamiento());
                        det.setIdEjercicio(ej.getIdEjercicio());
                        det.setDiaSemana(dia.getDia());
                        det.setSeries(ej.getSeries());
                        det.setRepeticiones(ej.getRepeticiones());
                        det.setPesoSugerido(BigDecimal.valueOf(ej.getPesoEstimado()));
                        det.setDescansoSegundos(ej.getDescanso());
                        det.setOrdenEjecucion(orden++);
                        detalleDAO.guardar(det);
                    }
                }
            }
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error guardando plan entrenamiento", e);
        }
    }

    // GUARDAR PLAN NUTRICIONAL (día por día)

    /** Devuelve la cantidad de comidas que NO se pudieron guardar (0 = todo bien, -1 = error general). */
    private int guardarPlanNutricional(PlanGenerado plan, int idAlumno) {
        int fallidas = 0;
        try {
            PlanNutricionalDAO        planDAO    = new PlanNutricionalDAO();
            DetallePlanNutricionalDAO detalleDAO = new DetallePlanNutricionalDAO();

            PlanNutricionalModelo modelo = new PlanNutricionalModelo();
            modelo.setIdAlumno(idAlumno);
            modelo.setNombre("Plan Nutricional IA — " + plan.getAlumno());
            modelo.setObjetivo(plan.getObjetivo());
            modelo.setCaloriasDiarias(BigDecimal.valueOf(plan.getCaloriasDiarias()));
            modelo.setProteinasDiarias(parsearMacro(plan.getProteinas()));
            modelo.setCarbosDiarios(parsearMacro(plan.getCarbohidratos()));
            modelo.setGrasasDiarias(parsearMacro(plan.getGrasas()));
            modelo.setFechaAsignacion(new java.sql.Date(System.currentTimeMillis()));
            modelo.setActivo(true);
            modelo.setGeneradoPorIa(true);

            if (planDAO.guardar(modelo)) {
                int idPlan = modelo.getIdPlanNutricional();
                List<PlanSemanalModelo> planSemanal = plan.getPlanSemanal();

                if (planSemanal != null && !planSemanal.isEmpty()) {
          // Guardar día por día con las 5 comidas
                    for (int i = 0; i < planSemanal.size(); i++) {
                        PlanSemanalModelo ps = planSemanal.get(i);
                        int diaSemana = mapearDiaANumero(ps.getDia(), i);
                        String tipoDia = ps.getTipoDia();

                        if (!guardarComidaDia(detalleDAO, idPlan, "DESAYUNO", ps.getDesayuno(), diaSemana, tipoDia, 1)) fallidas++;
                        if (!guardarComidaDia(detalleDAO, idPlan, "MEDIA_MANANA", ps.getMediaManana(), diaSemana, tipoDia, 2)) fallidas++;
                        if (!guardarComidaDia(detalleDAO, idPlan, "ALMUERZO", ps.getAlmuerzo(), diaSemana, tipoDia, 3)) fallidas++;
                        if (!guardarComidaDia(detalleDAO, idPlan, "MERIENDA", ps.getMerienda(), diaSemana, tipoDia, 4)) fallidas++;
                        if (!guardarComidaDia(detalleDAO, idPlan, "CENA", ps.getCena(), diaSemana, tipoDia, 5)) fallidas++;
                    }
                } else {
                    // Fallback — resumen general sin desglose por día
                    guardarDetalleNut(detalleDAO, idPlan, "DESAYUNO", plan.getDesayuno(), 1);
                    guardarDetalleNut(detalleDAO, idPlan, "ALMUERZO", plan.getAlmuerzo(), 2);
                    guardarDetalleNut(detalleDAO, idPlan, "CENA",     plan.getCena(),     3);
                }
            } else {
                LOG.severe("No se pudo guardar el plan nutricional del alumno " + idAlumno);
                return -1;
            }
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error guardando plan nutricional", e);
            return -1;
        }
        if (fallidas > 0) {
            LOG.severe("Plan nutricional del alumno " + idAlumno + ": " + fallidas + " comidas no se guardaron");
        }
        return fallidas;
    }

    private int mapearDiaANumero(String nombreDia, int indiceFallback) {
        for (int i = 0; i < DIAS_ORDEN.length; i++) {
            if (DIAS_ORDEN[i].equalsIgnoreCase(nombreDia)) return i + 1;
        }
        return indiceFallback + 1;
    }

    /** Devuelve true si se guardo (o no habia nada que guardar) y false si el INSERT fallo. */
    private boolean guardarComidaDia(DetallePlanNutricionalDAO dao, int idPlan, String comida,
                                     String descripcion, int diaSemana, String tipoDia, int orden) {
        if (descripcion == null || descripcion.trim().isEmpty()) return true;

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
        return dao.guardar(d);
    }

    private void guardarDetalleNut(DetallePlanNutricionalDAO dao, int idPlan,
                                   String comida, String desc, int orden) {
        if (desc == null || desc.trim().isEmpty()) return;
        DetallePlanNutricionalModelo d = new DetallePlanNutricionalModelo();
        d.setIdPlanNutricional(idPlan);
        d.setIdAlimento(null);
        d.setComida(comida);
        d.setDescripcion(desc);
        d.setCantidad(BigDecimal.ONE);
        d.setCaloriasParcial(BigDecimal.ZERO);
        d.setOrdenComida(orden);
        dao.guardar(d);
    }

    // Construcción JSON

    private JsonObject alumnoToJson(AlumnoModelo a) {
        JsonObject obj = new JsonObject();
        obj.addProperty("idAlumno",  a.getIdAlumno());
        obj.addProperty("nombre",    defaultStr(a.getNombre()));
        obj.addProperty("apellido",  defaultStr(a.getApellido()));
        obj.addProperty("email",     defaultStr(a.getEmail()));
        obj.addProperty("telefono",  defaultStr(a.getTelefono()));
        obj.addProperty("documento", defaultStr(a.getDocumento()));
        obj.addProperty("objetivo",  defaultStr(a.getObjetivo()));
        obj.addProperty("nivel",     defaultStr(a.getNivel()));
        obj.addProperty("activo",    a.getActivo() != null ? a.getActivo() : true);
        obj.addProperty("fechaIngreso", a.getFechaIngreso() != null ? a.getFechaIngreso().toString() : "");
        return obj;
    }

    private JsonObject alumnoToJsonCompleto(AlumnoModelo a) {
        JsonObject obj = alumnoToJson(a);
        obj.addProperty("fechaNacimiento",            a.getFechaNacimiento() != null ? a.getFechaNacimiento().toString() : "");
        obj.addProperty("direccion",                  defaultStr(a.getDireccion()));
        obj.addProperty("contactoEmergenciaNombre",   defaultStr(a.getContactoEmergenciaNombre()));
        obj.addProperty("contactoEmergenciaTelefono", defaultStr(a.getContactoEmergenciaTelefono()));
        obj.addProperty("peso",                       a.getPeso()   != null ? a.getPeso()   : 0.0);
        obj.addProperty("altura",                     a.getAltura() != null ? a.getAltura() : 0.0);
        obj.addProperty("diasDisponibles",            a.getDiasDisponibles() != null ? a.getDiasDisponibles() : 0);
        obj.addProperty("restriccionesMedicas",       defaultStr(a.getRestriccionesMedicas()));
        obj.addProperty("restriccionesAlimentarias",  defaultStr(a.getRestriccionesAlimentarias()));
        obj.addProperty("observaciones",              defaultStr(a.getObservaciones()));
        obj.addProperty("qrUrl",                      "QRServlet?id_alumno=" + a.getIdAlumno());
        return obj;
    }

    private JsonObject construirRespuestaPlan(PlanGenerado plan) {
        JsonObject json = new JsonObject();
        json.addProperty("alumno",           plan.getAlumno());
        json.addProperty("objetivo",         plan.getObjetivo());
        json.addProperty("nivel",            plan.getNivel());
        json.addProperty("dias_semana",      plan.getRutina().size());
        json.add("rutina",                   construirRutinaJson(plan.getRutina()));
        json.addProperty("calorias_diarias", plan.getCaloriasDiarias());
        json.addProperty("proteinas",        quitarUnidad(plan.getProteinas()));
        json.addProperty("carbohidratos",    quitarUnidad(plan.getCarbohidratos()));
        json.addProperty("grasas",           quitarUnidad(plan.getGrasas()));

    // Plan semanal día por día
        json.add("plan_semanal", construirPlanSemanalJson(plan.getPlanSemanal()));

        JsonObject nut = new JsonObject();
        nut.addProperty("desayuno", plan.getDesayuno());
        nut.addProperty("almuerzo", plan.getAlmuerzo());
        nut.addProperty("cena",     plan.getCena());
        nut.addProperty("tips",     plan.getTipsNutricion());
        json.add("nutricion", nut);
        json.addProperty("mensaje", plan.getMensaje());
        return json;
    }

    private JsonArray construirPlanSemanalJson(List<PlanSemanalModelo> planSemanal) {
        JsonArray arr = new JsonArray();
        if (planSemanal == null) return arr;
        for (PlanSemanalModelo ps : planSemanal) {
            JsonObject diaJson = new JsonObject();
            diaJson.addProperty("dia",          ps.getDia());
            diaJson.addProperty("tipo_dia",      ps.getTipoDia());
            diaJson.addProperty("desayuno",      ps.getDesayuno());
            diaJson.addProperty("media_manana",  ps.getMediaManana());
            diaJson.addProperty("almuerzo",      ps.getAlmuerzo());
            diaJson.addProperty("merienda",      ps.getMerienda());
            diaJson.addProperty("cena",          ps.getCena());
            arr.add(diaJson);
        }
        return arr;
    }

    private JsonArray construirRutinaJson(List<DiaRutina> rutina) {
        JsonArray arr = new JsonArray();
        for (DiaRutina dia : rutina) {
            JsonObject obj = new JsonObject();
            obj.addProperty("dia",  "Día " + dia.getDia());
            obj.addProperty("tipo", dia.getTipo());
            obj.add("ejercicios",   construirEjerciciosJson(dia.getEjercicios()));
            arr.add(obj);
        }
        return arr;
    }

    private JsonArray construirEjerciciosJson(List<EjercicioPlan> ejercicios) {
        JsonArray arr = new JsonArray();
        for (EjercicioPlan ej : ejercicios) {
            JsonObject obj = new JsonObject();
            obj.addProperty("idEjercicio",  ej.getIdEjercicio());
            obj.addProperty("nombre",        ej.getNombre());
            obj.addProperty("series",        ej.getSeries());
            obj.addProperty("repeticiones",  ej.getRepeticiones());
            obj.addProperty("pesoEstimado",  ej.getPesoEstimado());
            obj.addProperty("descanso",      ej.getDescanso() + "s");
            arr.add(obj);
        }
        return arr;
    }

    // Utilidades

    private void prepararRespuestaJSON(HttpServletResponse response) {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
    }

    private void escribirError(PrintWriter out, String mensaje) {
        JsonObject error = new JsonObject();
        error.addProperty("error", mensaje);
        out.write(gson.toJson(error));
    }

    private String quitarUnidad(String valor) {
        return valor != null ? valor.replace("g", "").trim() : "0";
    }

    private BigDecimal parsearMacro(String valor) {
        try { return BigDecimal.valueOf(Double.parseDouble(quitarUnidad(valor))); }
        catch (NumberFormatException e) { return BigDecimal.ZERO; }
    }

    private static String defaultStr(String value) {
        return value != null ? value : "";
    }

    private int parsearId(String idParam, PrintWriter out, HttpServletResponse response) {
        try { return Integer.parseInt(idParam); }
        catch (NumberFormatException e) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            escribirError(out, "ID inválido: " + idParam);
            return -1;
        }
    }
}
