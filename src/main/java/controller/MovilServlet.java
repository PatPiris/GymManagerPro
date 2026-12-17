package controller;

import DAO.AuditoriaDAO;
import DAO.Conexion;
import DAO.SeguimientoDiarioDAO;
import DAO.SeguimientoDiarioDAO.Item;
import DAO.SeguimientoDiarioDAO.PlanRef;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import ia.AsistenteIA;
import org.json.JSONArray;
import org.json.JSONObject;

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
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * API de la APP MOVIL del alumno (Flutter).
 *
 * Es una ruta publica en RolFilter: no usa la sesion web, usa su propio token.
 *
 *   POST action=login          token (el texto del QR)          -> {success, sesion, idAlumno, nombre, apellido}
 *   POST action=logout         sesion
 *   GET  action=hoy            sesion [fecha=AAAA-MM-DD]        -> plan del dia (entrenamiento + nutricion)
 *   POST action=marcar         sesion tipo id_detalle cumplido [fecha]   (CRUD 1: marcar / desmarcar)
 *   GET  action=pagos          sesion                           -> cuotas y fechas de vencimiento
 *   GET  action=medidas        sesion                           -> mis mediciones         (CRUD 2)
 *   GET  action=metas sesion                                          (listar metas)
 *   POST action=meta-guardar sesion [id] titulo [descripcion] [fecha_limite] [cumplida]  (crear / editar)
 *   POST action=meta-eliminar sesion id
 *   POST action=ia-chat sesion mensaje                        -> {respuesta}  (pregunta al asistente IA / Gemini; se guarda en consultas_ia)
 *   GET  action=ia-historial sesion                           -> mis ultimas conversaciones con el asistente
 *   POST action=ia-borrar sesion                              -> borra mi historial con el asistente
 *   POST action=medida-guardar sesion [id] fecha peso [cintura] [nota]   (crear / editar)
 *   POST action=medida-eliminar sesion id
 *
 * Todas las respuestas son JSON. Los errores traen {"success":false,"error":"..."}.
 * CORS abierto (Access-Control-Allow-Origin: *) para que funcione desde Flutter Web en Chrome.
 */
@WebServlet("/MovilServlet")
public class MovilServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(MovilServlet.class.getName());
    private static final ZoneId ZONA = ZoneId.of("America/Asuncion");
    private static final long DURACION_SESION_MS = 12L * 60 * 60 * 1000;   // 12 horas
    private static final int DIAS_ATRAS_ALUMNO = 1;                          // igual que el portal web
    private static final String[] DIAS = {"", "Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo"};

    /** token de la app -> alumno. En memoria: se pierde si se reinicia Tomcat (el alumno vuelve a entrar). */
    private static final Map<String, Sesion> SESIONES = new ConcurrentHashMap<>();

    private static class Sesion {
        final int idAlumno;
        final String nombre;
        final String apellido;
        final long expira;
        Sesion(int idAlumno, String nombre, String apellido) {
            this.idAlumno = idAlumno;
            this.nombre = nombre;
            this.apellido = apellido;
            this.expira = System.currentTimeMillis() + DURACION_SESION_MS;
        }
    }

    private final Gson gson = new Gson();
    private final SeguimientoDiarioDAO dao = new SeguimientoDiarioDAO();

    // Entrada

    @Override
    protected void doOptions(HttpServletRequest request, HttpServletResponse response) {
        cors(response);
        response.setStatus(HttpServletResponse.SC_NO_CONTENT);
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        atender(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        atender(request, response);
    }

    private void atender(HttpServletRequest request, HttpServletResponse response) throws IOException {
        request.setCharacterEncoding("UTF-8");
        cors(response);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        String action = v(request.getParameter("action"));
        try (PrintWriter out = response.getWriter()) {
            try {
                if ("login".equals(action)) { login(out, request, response); return; }

                Sesion s = sesion(request);
                if (s == null) { error(out, response, 401, "Sesión vencida. Ingresá de nuevo con tu QR."); return; }

                switch (action) {
                    case "logout":          SESIONES.remove(v(request.getParameter("sesion"))); ok(out, "Sesión cerrada"); break;
                    case "hoy":             hoy(out, request, response, s); break;
                    case "marcar":          marcar(out, request, response, s); break;
                    case "pagos":           pagos(out, response, s); break;
                    case "medidas":         medidas(out, response, s); break;
                    case "medida-guardar":  medidaGuardar(out, request, response, s); break;
                    case "medida-eliminar": medidaEliminar(out, request, response, s); break;
                    case "metas":           metas(out, response, s); break;
                    case "meta-guardar":    metaGuardar(out, request, response, s); break;
                    case "meta-eliminar":   metaEliminar(out, request, response, s); break;
                    case "ia-chat":         iaChat(out, request, response, s); break;
                    case "ia-historial":    iaHistorial(out, response, s); break;
                    case "ia-borrar":       iaBorrar(out, s); break;
                    default:                error(out, response, 400, "Acción no válida");
                }
            } catch (Exception e) {
                LOG.log(Level.SEVERE, "Error en MovilServlet (" + action + ")", e);
                error(out, response, 500, "Error interno del servidor");
            }
        }
    }

    // LOGIN (por QR, igual que el portal web)

    private void login(PrintWriter out, HttpServletRequest request, HttpServletResponse response) throws SQLException {
        String token = v(request.getParameter("token")).trim();
        if (token.isEmpty()) { error(out, response, 400, "Ingresá el código de tu QR"); return; }

        String sql = "SELECT id_alumno, nombre, apellido FROM alumnos WHERE qr_token = ? AND activo = true";
        try (Connection con = Conexion.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, token);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    AuditoriaDAO.registrar((Integer) null, "alumnos", "LOGIN_FALLIDO", (Integer) null,
                            "App móvil | QR no reconocido o alumno inactivo | IP: " + request.getRemoteAddr());
                    error(out, response, 401, "QR no reconocido o alumno inactivo");
                    return;
                }

                int id = rs.getInt("id_alumno");
                Sesion s = new Sesion(id, v(rs.getString("nombre")), v(rs.getString("apellido")));
                limpiarVencidas();
                String clave = UUID.randomUUID().toString();
                SESIONES.put(clave, s);
                registrarAcceso(id, request.getRemoteAddr());
                AuditoriaDAO.registrar((Integer) null, "alumnos", "LOGIN", id,
                        "App móvil | Ingreso del alumno: " + (s.nombre + " " + s.apellido).trim() + " (ID " + id + ") | IP: " + request.getRemoteAddr());

                JsonObject j = new JsonObject();
                j.addProperty("success", true);
                j.addProperty("sesion", clave);
                j.addProperty("idAlumno", id);
                j.addProperty("nombre", s.nombre);
                j.addProperty("apellido", s.apellido);
                out.write(gson.toJson(j));
                LOG.info("App móvil: ingreso del alumno ID " + id);
            }
        }
    }

    private void registrarAcceso(int idAlumno, String ip) {
        String sql = "INSERT INTO log_accesos_alumno (id_alumno, metodo_ingreso, ip_origen) VALUES (?, 'QR', ?)";
        try (Connection con = Conexion.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idAlumno);
            ps.setString(2, ip);
            ps.executeUpdate();
        } catch (SQLException e) {
            LOG.log(Level.WARNING, "No se pudo registrar el acceso del alumno " + idAlumno, e);   // no corta el login
        }
    }

    // PLAN DEL DIA

    private void hoy(PrintWriter out, HttpServletRequest request, HttpServletResponse response, Sesion s) throws SQLException {
        LocalDate hoy = LocalDate.now(ZONA);
        LocalDate fecha = fecha(request.getParameter("fecha"), hoy);
        if (fecha == null) { error(out, response, 400, "Fecha inválida"); return; }

        int dia = fecha.getDayOfWeek().getValue();
        JsonObject j = new JsonObject();
        j.addProperty("success", true);
        j.addProperty("fecha", fecha.toString());
        j.addProperty("diaNombre", DIAS[dia]);
        j.addProperty("esHoy", fecha.equals(hoy));
        j.addProperty("puedeMarcar", puedeMarcar(fecha, hoy));
        j.add("entrenamiento", bloque(SeguimientoDiarioDAO.ENTRENAMIENTO, s.idAlumno, dia, fecha));
        j.add("nutricion", bloque(SeguimientoDiarioDAO.NUTRICION, s.idAlumno, dia, fecha));
        out.write(gson.toJson(j));
    }

    private JsonObject bloque(String tipo, int idAlumno, int dia, LocalDate fecha) throws SQLException {
        JsonObject b = new JsonObject();
        JsonArray items = new JsonArray();
        int cumplidos = 0;
        String estado;       // SIN_PLAN | SIN_INICIAR | VENCIDO | VIGENTE
        String nombre = "";

        PlanRef plan = dao.planParaFecha(tipo, idAlumno, fecha);
        if (plan == null) {
            estado = dao.inicioPrimerPlan(tipo, idAlumno) == null ? "SIN_PLAN" : "SIN_INICIAR";
        } else if (plan.vencido) {
            estado = "VENCIDO";
            nombre = v(plan.nombre);
        } else {
            estado = "VIGENTE";
            nombre = v(plan.nombre);
            List<Item> lista = dao.itemsDelDia(tipo, plan.id, idAlumno, dia, fecha);
            for (Item it : lista) {
                JsonObject o = new JsonObject();
                o.addProperty("idDetalle", it.idDetalle);
                o.addProperty("titulo", v(it.titulo));
                o.addProperty("detalle", v(it.detalle));
                o.addProperty("extra", v(it.extra));
                o.addProperty("cumplido", it.cumplido);
                items.add(o);
                if (it.cumplido) cumplidos++;
            }
        }
        b.addProperty("estado", estado);
        b.addProperty("plan", nombre);
        b.add("items", items);
        b.addProperty("cumplidos", cumplidos);
        b.addProperty("total", items.size());
        return b;
    }

    private boolean puedeMarcar(LocalDate fecha, LocalDate hoy) {
        return !fecha.isAfter(hoy) && !fecha.isBefore(hoy.minusDays(DIAS_ATRAS_ALUMNO));
    }

    // MARCAR / DESMARCAR (CRUD 1)

    private void marcar(PrintWriter out, HttpServletRequest request, HttpServletResponse response, Sesion s) throws SQLException {
        String tipo = v(request.getParameter("tipo"));
        int idDetalle = entero(request.getParameter("id_detalle"));
        if (idDetalle <= 0 || (!SeguimientoDiarioDAO.ENTRENAMIENTO.equals(tipo) && !SeguimientoDiarioDAO.NUTRICION.equals(tipo))) {
            error(out, response, 400, "Datos inválidos");
            return;
        }
        LocalDate hoy = LocalDate.now(ZONA);
        LocalDate fecha = fecha(request.getParameter("fecha"), hoy);
        if (fecha == null) { error(out, response, 400, "Fecha inválida"); return; }
        if (!puedeMarcar(fecha, hoy)) { error(out, response, 403, "Solo podés marcar el día de hoy (o el de ayer)"); return; }

        PlanRef plan = dao.planParaFecha(tipo, s.idAlumno, fecha);
        if (plan == null || plan.vencido) { error(out, response, 400, "No tenés un plan vigente para esa fecha"); return; }
        if (!dao.itemValido(tipo, idDetalle, s.idAlumno, fecha.getDayOfWeek().getValue(), plan.id)) {
            error(out, response, 400, "Ese ítem no corresponde a tu plan de ese día");
            return;
        }

        boolean cumplido = !"false".equalsIgnoreCase(v(request.getParameter("cumplido")));
        String quien = (s.nombre + " " + s.apellido).trim();
        boolean ok = dao.marcar(tipo, idDetalle, s.idAlumno, fecha, cumplido, quien.isEmpty() ? "Alumno" : quien, "ALUMNO");
        if (!ok) { error(out, response, 500, "No se pudo guardar"); return; }
        ok(out, cumplido ? "Marcado como cumplido" : "Desmarcado");
    }

    // PAGOS Y VENCIMIENTOS

    private void pagos(PrintWriter out, HttpServletResponse response, Sesion s) throws SQLException {
        String sql = "SELECT id_pago, descripcion, monto, fecha_pago, fecha_vencimiento, estado "
                   + "FROM pagos WHERE id_alumno = ? "
                   + "ORDER BY (CASE WHEN estado = 'PAGADO' THEN 1 ELSE 0 END), fecha_vencimiento ASC NULLS LAST, id_pago DESC "
                   + "LIMIT 60";
        LocalDate hoy = LocalDate.now(ZONA);
        JsonArray lista = new JsonArray();
        int pendientes = 0, vencidos = 0;
        String proximo = null;

        try (Connection con = Conexion.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, s.idAlumno);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Date venc = rs.getDate("fecha_vencimiento");
                    Date pago = rs.getDate("fecha_pago");
                    String estadoBd = rs.getString("estado") == null ? "PENDIENTE" : rs.getString("estado");
                    Long dias = venc == null ? null : ChronoUnit.DAYS.between(hoy, venc.toLocalDate());

                    String estado = estadoBd;     // un pendiente con vencimiento pasado se muestra VENCIDO
                    if (!"PAGADO".equals(estadoBd) && dias != null && dias < 0) estado = "VENCIDO";
                    if ("PENDIENTE".equals(estado)) {
                        pendientes++;
                        if (proximo == null && venc != null) proximo = venc.toString();
                    }
                    if ("VENCIDO".equals(estado)) vencidos++;

                    JsonObject o = new JsonObject();
                    o.addProperty("idPago", rs.getInt("id_pago"));
                    o.addProperty("descripcion", v(rs.getString("descripcion")));
                    o.addProperty("monto", rs.getBigDecimal("monto") == null ? "0" : rs.getBigDecimal("monto").toPlainString());
                    o.addProperty("fechaPago", pago == null ? "" : pago.toString());
                    o.addProperty("fechaVencimiento", venc == null ? "" : venc.toString());
                    o.addProperty("estado", estado);
                    if (dias != null && !"PAGADO".equals(estado)) o.addProperty("dias", dias);
                    lista.add(o);
                }
            }
        }
        JsonObject j = new JsonObject();
        j.addProperty("success", true);
        j.add("pagos", lista);
        j.addProperty("pendientes", pendientes);
        j.addProperty("vencidos", vencidos);
        if (proximo != null) j.addProperty("proximoVencimiento", proximo);
        out.write(gson.toJson(j));
    }

    // MI PROGRESO (CRUD 2)

    private void medidas(PrintWriter out, HttpServletResponse response, Sesion s) throws SQLException {
        String sql = "SELECT id_progreso, fecha, peso, cintura, nota FROM progreso_alumno "
                   + "WHERE id_alumno = ? ORDER BY fecha DESC, id_progreso DESC LIMIT 100";
        JsonArray lista = new JsonArray();
        try (Connection con = Conexion.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, s.idAlumno);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    JsonObject o = new JsonObject();
                    o.addProperty("id", rs.getInt("id_progreso"));
                    o.addProperty("fecha", rs.getDate("fecha").toString());
                    o.addProperty("peso", rs.getBigDecimal("peso").toPlainString());
                    BigDecimal c = rs.getBigDecimal("cintura");
                    o.addProperty("cintura", c == null ? "" : c.toPlainString());
                    o.addProperty("nota", v(rs.getString("nota")));
                    lista.add(o);
                }
            }
        }
        JsonObject j = new JsonObject();
        j.addProperty("success", true);
        j.add("medidas", lista);
        out.write(gson.toJson(j));
    }

    private void medidaGuardar(PrintWriter out, HttpServletRequest request, HttpServletResponse response, Sesion s) throws SQLException {
        int id = entero(request.getParameter("id"));           // vacio o <= 0 = registro nuevo
        LocalDate hoy = LocalDate.now(ZONA);
        LocalDate fecha = fecha(request.getParameter("fecha"), hoy);
        BigDecimal peso = decimal(request.getParameter("peso"));
        String cinturaTxt = v(request.getParameter("cintura")).trim();
        BigDecimal cintura = cinturaTxt.isEmpty() ? null : decimal(cinturaTxt);
        String nota = v(request.getParameter("nota")).trim();

        if (fecha == null)                  { error(out, response, 400, "Fecha inválida"); return; }
        if (fecha.isAfter(hoy))             { error(out, response, 400, "La fecha no puede ser futura"); return; }
        if (peso == null || peso.compareTo(new BigDecimal("20")) < 0 || peso.compareTo(new BigDecimal("400")) > 0) {
            error(out, response, 400, "El peso debe estar entre 20 y 400 kg");
            return;
        }
        if (!cinturaTxt.isEmpty() && (cintura == null || cintura.compareTo(new BigDecimal("30")) < 0
                || cintura.compareTo(new BigDecimal("250")) > 0)) {
            error(out, response, 400, "La cintura debe estar entre 30 y 250 cm");
            return;
        }
        if (nota.length() > 200) { error(out, response, 400, "La nota admite hasta 200 caracteres"); return; }

        boolean nuevo = id <= 0;
        try (Connection con = Conexion.getConnection()) {
            if (nuevo) {
                String sql = "INSERT INTO progreso_alumno (id_alumno, fecha, peso, cintura, nota) VALUES (?,?,?,?,?) RETURNING id_progreso";
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setInt(1, s.idAlumno);
                    ps.setDate(2, Date.valueOf(fecha));
                    ps.setBigDecimal(3, peso);
                    if (cintura == null) ps.setNull(4, Types.NUMERIC); else ps.setBigDecimal(4, cintura);
                    ps.setString(5, nota.isEmpty() ? null : nota);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) id = rs.getInt(1);
                    }
                }
            } else {
                // WHERE id_alumno = ?  -> un alumno nunca puede editar registros de otro
                String sql = "UPDATE progreso_alumno SET fecha = ?, peso = ?, cintura = ?, nota = ? "
                           + "WHERE id_progreso = ? AND id_alumno = ?";
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setDate(1, Date.valueOf(fecha));
                    ps.setBigDecimal(2, peso);
                    if (cintura == null) ps.setNull(3, Types.NUMERIC); else ps.setBigDecimal(3, cintura);
                    ps.setString(4, nota.isEmpty() ? null : nota);
                    ps.setInt(5, id);
                    ps.setInt(6, s.idAlumno);
                    if (ps.executeUpdate() == 0) { error(out, response, 404, "No se encontró esa medición"); return; }
                }
            }
        }
        AuditoriaDAO.registrar((Integer) null, "progreso_alumno", nuevo ? "CREAR" : "EDITAR", id,
                "App móvil | Alumno: " + (s.nombre + " " + s.apellido).trim() + " (ID " + s.idAlumno + ") | Peso: " + peso.toPlainString() + " kg | Fecha: " + fecha);
        ok(out, nuevo ? "Medición guardada" : "Medición actualizada");
    }

    private void medidaEliminar(PrintWriter out, HttpServletRequest request, HttpServletResponse response, Sesion s) throws SQLException {
        int id = entero(request.getParameter("id"));
        if (id <= 0) { error(out, response, 400, "Medición inválida"); return; }
        String sql = "DELETE FROM progreso_alumno WHERE id_progreso = ? AND id_alumno = ?";
        try (Connection con = Conexion.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.setInt(2, s.idAlumno);
            if (ps.executeUpdate() == 0) { error(out, response, 404, "No se encontró esa medición"); return; }
        }
        AuditoriaDAO.registrar((Integer) null, "progreso_alumno", "ELIMINAR", id, "App móvil | Alumno: " + (s.nombre + " " + s.apellido).trim() + " (ID " + s.idAlumno + ")");
        ok(out, "Medición eliminada");
    }

    // MIS METAS (CRUD 1)

    private void metas(PrintWriter out, HttpServletResponse response, Sesion s) throws SQLException {
        String sql = "SELECT id_meta, titulo, descripcion, fecha_limite, cumplida FROM metas_alumno "
                   + "WHERE id_alumno = ? ORDER BY cumplida ASC, fecha_limite ASC NULLS LAST, id_meta DESC LIMIT 100";
        JsonArray lista = new JsonArray();
        try (Connection con = Conexion.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, s.idAlumno);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    JsonObject o = new JsonObject();
                    o.addProperty("id", rs.getInt("id_meta"));
                    o.addProperty("titulo", v(rs.getString("titulo")));
                    o.addProperty("descripcion", v(rs.getString("descripcion")));
                    Date fl = rs.getDate("fecha_limite");
                    o.addProperty("fechaLimite", fl == null ? "" : fl.toString());
                    o.addProperty("cumplida", rs.getBoolean("cumplida"));
                    lista.add(o);
                }
            }
        }
        JsonObject j = new JsonObject();
        j.addProperty("success", true);
        j.add("metas", lista);
        out.write(gson.toJson(j));
    }

    private void metaGuardar(PrintWriter out, HttpServletRequest request, HttpServletResponse response, Sesion s) throws SQLException {
        int id = entero(request.getParameter("id"));           // vacio o <= 0 = meta nueva
        String titulo = v(request.getParameter("titulo")).trim();
        String descripcion = v(request.getParameter("descripcion")).trim();
        String limiteTxt = v(request.getParameter("fecha_limite")).trim();
        LocalDate limite = limiteTxt.isEmpty() ? null : fecha(limiteTxt, null);
        boolean cumplida = "true".equals(v(request.getParameter("cumplida")));

        if (titulo.isEmpty())             { error(out, response, 400, "Escribí el título de tu meta"); return; }
        if (titulo.length() > 100)        { error(out, response, 400, "El título admite hasta 100 caracteres"); return; }
        if (descripcion.length() > 200)   { error(out, response, 400, "La descripción admite hasta 200 caracteres"); return; }
        if (!limiteTxt.isEmpty() && limite == null) { error(out, response, 400, "Fecha límite inválida"); return; }

        boolean nueva = id <= 0;
        try (Connection con = Conexion.getConnection()) {
            if (nueva) {
                String sql = "INSERT INTO metas_alumno (id_alumno, titulo, descripcion, fecha_limite, cumplida) "
                           + "VALUES (?,?,?,?,?) RETURNING id_meta";
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setInt(1, s.idAlumno);
                    ps.setString(2, titulo);
                    ps.setString(3, descripcion.isEmpty() ? null : descripcion);
                    if (limite == null) ps.setNull(4, Types.DATE); else ps.setDate(4, Date.valueOf(limite));
                    ps.setBoolean(5, cumplida);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) id = rs.getInt(1);
                    }
                }
            } else {
                // WHERE id_alumno = ?  -> un alumno nunca puede editar metas de otro
                String sql = "UPDATE metas_alumno SET titulo = ?, descripcion = ?, fecha_limite = ?, cumplida = ? "
                           + "WHERE id_meta = ? AND id_alumno = ?";
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setString(1, titulo);
                    ps.setString(2, descripcion.isEmpty() ? null : descripcion);
                    if (limite == null) ps.setNull(3, Types.DATE); else ps.setDate(3, Date.valueOf(limite));
                    ps.setBoolean(4, cumplida);
                    ps.setInt(5, id);
                    ps.setInt(6, s.idAlumno);
                    if (ps.executeUpdate() == 0) { error(out, response, 404, "No se encontró esa meta"); return; }
                }
            }
        }
        AuditoriaDAO.registrar((Integer) null, "metas_alumno", nueva ? "CREAR" : "EDITAR", id,
                "App móvil | Alumno: " + (s.nombre + " " + s.apellido).trim() + " (ID " + s.idAlumno + ") | Meta: " + titulo
                + (cumplida ? " | Cumplida" : ""));
        ok(out, nueva ? "Meta guardada" : "Meta actualizada");
    }

    private void metaEliminar(PrintWriter out, HttpServletRequest request, HttpServletResponse response, Sesion s) throws SQLException {
        int id = entero(request.getParameter("id"));
        if (id <= 0) { error(out, response, 400, "Meta inválida"); return; }
        String sql = "DELETE FROM metas_alumno WHERE id_meta = ? AND id_alumno = ?";
        try (Connection con = Conexion.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.setInt(2, s.idAlumno);
            if (ps.executeUpdate() == 0) { error(out, response, 404, "No se encontró esa meta"); return; }
        }
        AuditoriaDAO.registrar((Integer) null, "metas_alumno", "ELIMINAR", id,
                "App móvil | Alumno: " + (s.nombre + " " + s.apellido).trim() + " (ID " + s.idAlumno + ")");
        ok(out, "Meta eliminada");
    }

    // ASISTENTE IA (chat con Gemini)

    private static final int IA_MAX_CARACTERES = 500;     // largo maximo de una pregunta
    private static final int IA_MAX_POR_HORA   = 20;      // limite de preguntas por alumno por hora
    private static final int IA_TURNOS_CONTEXTO = 6;      // cuantos intercambios anteriores se envian a Gemini

    private final AsistenteIA asistente = new AsistenteIA();

    private void iaChat(PrintWriter out, HttpServletRequest request, HttpServletResponse response, Sesion s) throws SQLException {
        String pregunta = v(request.getParameter("mensaje")).trim();
        if (pregunta.isEmpty())                     { error(out, response, 400, "Escribí tu pregunta"); return; }
        if (pregunta.length() > IA_MAX_CARACTERES)  { error(out, response, 400, "La pregunta admite hasta " + IA_MAX_CARACTERES + " caracteres"); return; }

        // Limite por hora (cuenta lo guardado en la base, asi sobrevive a un reinicio de Tomcat)
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(
                "SELECT COUNT(*) FROM consultas_ia WHERE id_alumno = ? AND creado_en > NOW() - INTERVAL '1 hour'")) {
            ps.setInt(1, s.idAlumno);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getInt(1) >= IA_MAX_POR_HORA) {
                    error(out, response, 429, "Hiciste muchas preguntas seguidas. Probá de nuevo en un rato.");
                    return;
                }
            }
        }

        String contexto = contextoIa(s);
        JSONArray historial = historialIa(s.idAlumno);

        String respuesta;
        try {
            respuesta = asistente.responder(contexto, historial, pregunta);
        } catch (AsistenteIA.AsistenteException e) {
            LOG.log(Level.WARNING, "Asistente IA: " + e.getMessage(), e);
            error(out, response, 502, e.getMessage());
            return;
        }

        int id = -1;
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(
                "INSERT INTO consultas_ia (id_alumno, pregunta, respuesta) VALUES (?,?,?) RETURNING id_consulta")) {
            ps.setInt(1, s.idAlumno);
            ps.setString(2, pregunta);
            ps.setString(3, respuesta);
            try (ResultSet rs = ps.executeQuery()) { if (rs.next()) id = rs.getInt(1); }
        }
        AuditoriaDAO.registrar((Integer) null, "consultas_ia", "CREAR", id,
                "App móvil | Alumno: " + (s.nombre + " " + s.apellido).trim() + " (ID " + s.idAlumno + ") | Consulta al asistente IA");

        JsonObject j = new JsonObject();
        j.addProperty("success", true);
        j.addProperty("id", id);
        j.addProperty("respuesta", respuesta);
        out.write(gson.toJson(j));
    }

    private void iaHistorial(PrintWriter out, HttpServletResponse response, Sesion s) throws SQLException {
        String sql = "SELECT id_consulta, pregunta, respuesta, creado_en FROM ("
                   + "  SELECT id_consulta, pregunta, respuesta, creado_en FROM consultas_ia "
                   + "  WHERE id_alumno = ? ORDER BY creado_en DESC, id_consulta DESC LIMIT 30"
                   + ") t ORDER BY creado_en ASC, id_consulta ASC";
        JsonArray lista = new JsonArray();
        try (Connection con = Conexion.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, s.idAlumno);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    JsonObject o = new JsonObject();
                    o.addProperty("id", rs.getInt("id_consulta"));
                    o.addProperty("pregunta", v(rs.getString("pregunta")));
                    o.addProperty("respuesta", v(rs.getString("respuesta")));
                    o.addProperty("fecha", rs.getTimestamp("creado_en").toString());
                    lista.add(o);
                }
            }
        }
        JsonObject j = new JsonObject();
        j.addProperty("success", true);
        j.add("mensajes", lista);
        out.write(gson.toJson(j));
    }

    private void iaBorrar(PrintWriter out, Sesion s) throws SQLException {
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement("DELETE FROM consultas_ia WHERE id_alumno = ?")) {
            ps.setInt(1, s.idAlumno);
            ps.executeUpdate();
        }
        AuditoriaDAO.registrar((Integer) null, "consultas_ia", "ELIMINAR", s.idAlumno,
                "App móvil | Alumno: " + (s.nombre + " " + s.apellido).trim() + " (ID " + s.idAlumno + ") | Borró su historial con el asistente IA");
        ok(out, "Historial borrado");
    }

    /** Ultimos intercambios guardados, en el formato que espera AsistenteIA. */
    private JSONArray historialIa(int idAlumno) throws SQLException {
        String sql = "SELECT pregunta, respuesta FROM ("
                   + "  SELECT pregunta, respuesta, creado_en, id_consulta FROM consultas_ia "
                   + "  WHERE id_alumno = ? ORDER BY creado_en DESC, id_consulta DESC LIMIT ?"
                   + ") t ORDER BY creado_en ASC, id_consulta ASC";
        JSONArray h = new JSONArray();
        try (Connection con = Conexion.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idAlumno);
            ps.setInt(2, IA_TURNOS_CONTEXTO);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    h.put(new JSONObject().put("role", "user").put("text", v(rs.getString("pregunta"))));
                    h.put(new JSONObject().put("role", "model").put("text", v(rs.getString("respuesta"))));
                }
            }
        }
        return h;
    }

    /** Datos reales del alumno que se le pasan a Gemini para personalizar la respuesta. */
    private String contextoIa(Sesion s) throws SQLException {
        StringBuilder c = new StringBuilder();
        c.append("Nombre: ").append(s.nombre).append('\n');
        LocalDate hoy = LocalDate.now(ZONA);
        c.append("Hoy es ").append(DIAS[hoy.getDayOfWeek().getValue()]).append(' ').append(hoy).append('\n');

        String sql = "SELECT objetivo::text AS objetivo, nivel::text AS nivel, dias_disponibles, "
                   + "restricciones_medicas, restricciones_alimentarias, peso, altura "
                   + "FROM alumnos WHERE id_alumno = ?";
        try (Connection con = Conexion.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, s.idAlumno);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    c.append("Objetivo: ").append(v(rs.getString("objetivo"))).append('\n');
                    c.append("Nivel: ").append(v(rs.getString("nivel"))).append('\n');
                    int dias = rs.getInt("dias_disponibles");
                    if (!rs.wasNull()) c.append("Días disponibles por semana: ").append(dias).append('\n');
                    String rm = v(rs.getString("restricciones_medicas")).trim();
                    String ra = v(rs.getString("restricciones_alimentarias")).trim();
                    if (!rm.isEmpty()) c.append("Restricciones médicas: ").append(rm).append('\n');
                    if (!ra.isEmpty()) c.append("Restricciones alimentarias: ").append(ra).append('\n');
                }
            }
        }

        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(
                "SELECT fecha, peso FROM progreso_alumno WHERE id_alumno = ? ORDER BY fecha DESC, id_progreso DESC LIMIT 1")) {
            ps.setInt(1, s.idAlumno);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) c.append("Último peso registrado: ").append(rs.getBigDecimal("peso").toPlainString())
                                .append(" kg (").append(rs.getDate("fecha")).append(")\n");
            }
        }

        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(
                "SELECT titulo FROM metas_alumno WHERE id_alumno = ? AND cumplida = false ORDER BY creado_en DESC LIMIT 5")) {
            ps.setInt(1, s.idAlumno);
            try (ResultSet rs = ps.executeQuery()) {
                StringBuilder m = new StringBuilder();
                while (rs.next()) { if (m.length() > 0) m.append("; "); m.append(rs.getString("titulo")); }
                if (m.length() > 0) c.append("Metas pendientes: ").append(m).append('\n');
            }
        }

        c.append(resumenPlanIa("Plan de entrenamiento vigente", SeguimientoDiarioDAO.ENTRENAMIENTO, s.idAlumno, hoy));
        c.append(resumenPlanIa("Plan nutricional vigente", SeguimientoDiarioDAO.NUTRICION, s.idAlumno, hoy));
        return c.toString();
    }

    /**
     * Resumen del plan VIGENTE COMPLETO (los 7 días de la semana) para el contexto de Gemini.
     *
     * Antes se enviaba solo el día de hoy; ahora el asistente conoce todo el plan, así puede
     * responder "¿qué me toca mañana?" o "¿cuántos días entreno por semana?".
     * El estado [hecho] / [pendiente] se marca únicamente en el día de hoy, porque es el único
     * que el alumno puede estar cumpliendo en este momento.
     */
    private String resumenPlanIa(String rotulo, String tipo, int idAlumno, LocalDate hoy) throws SQLException {
        PlanRef plan = dao.planParaFecha(tipo, idAlumno, hoy);
        if (plan == null)  return rotulo + ": el alumno no tiene un plan vigente\n";
        if (plan.vencido)  return rotulo + " (plan " + v(plan.nombre) + "): vencido\n";

        int diaHoy = hoy.getDayOfWeek().getValue();
        LocalDate lunes = hoy.minusDays(diaHoy - 1);      // lunes de la semana en curso

        StringBuilder sb = new StringBuilder(rotulo).append(" (plan ").append(v(plan.nombre)).append("):\n");
        boolean hayAlgo = false;

        for (int d = 1; d <= 7; d++) {
            List<Item> lista = dao.itemsDelDia(tipo, plan.id, idAlumno, d, lunes.plusDays(d - 1));
            if (lista == null || lista.isEmpty()) continue;
            hayAlgo = true;

            sb.append("  ").append(DIAS[d]);
            if (d == diaHoy) sb.append(" (HOY)");
            sb.append(": ");

            boolean primero = true;
            for (Item it : lista) {
                if (!primero) sb.append("; ");
                primero = false;
                sb.append(v(it.titulo));
                String det = v(it.detalle).trim();
                if (!det.isEmpty()) sb.append(" (").append(det).append(')');
                if (d == diaHoy) sb.append(it.cumplido ? " [hecho]" : " [pendiente]");
            }
            sb.append('\n');
        }

        if (!hayAlgo) return rotulo + " (plan " + v(plan.nombre) + "): sin actividades cargadas\n";
        return sb.toString();
    }

    // Utilidades

    private Sesion sesion(HttpServletRequest request) {
        String clave = v(request.getParameter("sesion"));
        if (clave.isEmpty()) return null;
        Sesion s = SESIONES.get(clave);
        if (s == null) return null;
        if (s.expira < System.currentTimeMillis()) { SESIONES.remove(clave); return null; }
        return s;
    }

    private void limpiarVencidas() {
        long ahora = System.currentTimeMillis();
        SESIONES.entrySet().removeIf(e -> e.getValue().expira < ahora);
    }

    private void cors(HttpServletResponse r) {
        r.setHeader("Access-Control-Allow-Origin", "*");
        r.setHeader("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        r.setHeader("Access-Control-Allow-Headers", "Content-Type");
    }

    private void ok(PrintWriter out, String mensaje) {
        JsonObject j = new JsonObject();
        j.addProperty("success", true);
        j.addProperty("mensaje", mensaje);
        out.write(gson.toJson(j));
    }

    private void error(PrintWriter out, HttpServletResponse response, int status, String mensaje) {
        response.setStatus(status);
        JsonObject j = new JsonObject();
        j.addProperty("success", false);
        j.addProperty("error", mensaje);
        out.write(gson.toJson(j));
    }

    private LocalDate fecha(String valor, LocalDate porDefecto) {
        if (valor == null || valor.trim().isEmpty()) return porDefecto;
        try { return LocalDate.parse(valor.trim()); }
        catch (DateTimeParseException e) { return null; }
    }

    private int entero(String valor) {
        try { return Integer.parseInt(valor == null ? "" : valor.trim()); }
        catch (NumberFormatException e) { return -1; }
    }

    private BigDecimal decimal(String valor) {
        try { return new BigDecimal(valor == null ? "" : valor.trim().replace(',', '.')); }
        catch (NumberFormatException e) { return null; }
    }

    private static String v(String s) { return s == null ? "" : s; }
}