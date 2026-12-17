package controller;

import DAO.AuditoriaDAO;
import DAO.Conexion;
import DAO.EjercicioDAO;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import modelo.EjercicioModelo;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import com.google.gson.JsonArray;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * ABM de la base de ejercicios (RF-016).
 *
 *   GET  ?action=listar            -> todos los ejercicios (activos e inactivos)
 *   GET  ?action=buscar&id=N       -> un ejercicio
 *   POST action=guardar            -> alta (sin id) o edicion (con id)
 *   POST action=estado&id=N&activo -> activar / desactivar
 *   POST action=eliminar&id=N      -> elimina; si el ejercicio ya esta en algun plan
 *                                     se DESACTIVA en vez de borrarlo, para no romper
 *                                     los planes existentes.
 *
 * Permisos: los resuelve RolFilter (ADMIN y ENTRENADOR).
 */
@WebServlet("/EjercicioServlet")
public class EjercicioServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(EjercicioServlet.class.getName());
    private final EjercicioDAO dao = new EjercicioDAO();
    private final Gson gson = new Gson();

    // GET

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        prepararJSON(response);
        String action = texto(request.getParameter("action"));
        try (PrintWriter out = response.getWriter()) {
            switch (action) {
                case "listar":
                    out.write(gson.toJson(dao.listar()));
                    break;
                case "opciones":
                    out.write(gson.toJson(opciones()));
                    break;
                case "buscar":
                    EjercicioModelo e = dao.findById(entero(request.getParameter("id")));
                    if (e == null) {
                        response.setStatus(404);
                        out.write(respuesta(false, "Ejercicio no encontrado"));
                    } else {
                        out.write(gson.toJson(e));
                    }
                    break;
                default:
                    response.setStatus(400);
                    out.write(respuesta(false, "Acción no válida"));
            }
        }
    }

    // POST

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        request.setCharacterEncoding("UTF-8");
        prepararJSON(response);
        String action = texto(request.getParameter("action"));
        try (PrintWriter out = response.getWriter()) {
            switch (action) {
                case "guardar":  guardar(request, out);   break;
                case "estado":   estado(request, out);    break;
                case "eliminar": eliminar(request, out);  break;
                default:
                    response.setStatus(400);
                    out.write(respuesta(false, "Acción no válida"));
            }
        }
    }

    private void guardar(HttpServletRequest request, PrintWriter out) {
        try {
            int id = entero(request.getParameter("id"));
            String nombre = texto(request.getParameter("nombre"));
            String grupo  = texto(request.getParameter("grupoMuscular"));
            String video  = texto(request.getParameter("urlVideo"));

            if (nombre.isEmpty())         { out.write(respuesta(false, "Ingresá el nombre del ejercicio")); return; }
            if (nombre.length() > 100)    { out.write(respuesta(false, "El nombre es demasiado largo (máximo 100 caracteres)")); return; }
            if (grupo.isEmpty())          { out.write(respuesta(false, "Ingresá el grupo muscular")); return; }
            if (!video.isEmpty() && !video.matches("(?i)^https?://\\S+$")) {
                out.write(respuesta(false, "El enlace del video debe comenzar con http:// o https://"));
                return;
            }

            EjercicioModelo repetido = dao.findByNombre(nombre);
            if (repetido != null && repetido.getIdEjercicio() != id) {
                out.write(respuesta(false, "Ya existe un ejercicio con ese nombre"));
                return;
            }

            String nivel    = vacioANull(request.getParameter("nivel"));
            String objetivo = vacioANull(request.getParameter("objetivoPrincipal"));
            boolean activo  = !"false".equals(request.getParameter("activo"));

            // nivel y objetivo_principal son tipos ENUM de PostgreSQL: se castea de forma
            // explicita para que funcione con cualquier configuracion de la conexion.
            String sql = (id > 0)
                ? "UPDATE ejercicios SET nombre=?, grupo_muscular=?, descripcion=?, nivel=?::nivel_tipo, "
                + "objetivo_principal=?::objetivo_tipo, url_video=?, imagen_referencia=?, activo=? WHERE id_ejercicio=?"
                : "INSERT INTO ejercicios (nombre, grupo_muscular, descripcion, nivel, objetivo_principal, "
                + "url_video, imagen_referencia, activo) VALUES (?, ?, ?, ?::nivel_tipo, ?::objetivo_tipo, ?, ?, ?)";
            try (Connection con = Conexion.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setString(1, nombre);
                ps.setString(2, grupo);
                setTextoONull(ps, 3, request.getParameter("descripcion"));
                setTextoONull(ps, 4, nivel);
                setTextoONull(ps, 5, objetivo);
                setTextoONull(ps, 6, video);
                setTextoONull(ps, 7, request.getParameter("imagenReferencia"));
                ps.setBoolean(8, activo);
                if (id > 0) ps.setInt(9, id);
                boolean ok = ps.executeUpdate() > 0;
                if (ok) AuditoriaDAO.registrar(request, "ejercicios", id > 0 ? "EDITAR" : "CREAR", id > 0 ? id : null, "Ejercicio: " + nombre);
                out.write(respuesta(ok, ok ? (id > 0 ? "Ejercicio actualizado" : "Ejercicio creado")
                                           : "No se pudo guardar el ejercicio"));
            } catch (SQLException sx) {
                if ("22P02".equals(sx.getSQLState())) {   // valor que no pertenece al ENUM
                    out.write(respuesta(false, "El nivel o el objetivo elegido no está permitido en la base de datos"));
                } else {
                    throw sx;
                }
            }
        } catch (Exception ex) {
            LOG.log(Level.SEVERE, "Error guardando ejercicio", ex);
            out.write(respuesta(false, "Error al guardar el ejercicio"));
        }
    }

    private void estado(HttpServletRequest request, PrintWriter out) {
        try {
            int id = entero(request.getParameter("id"));
            if (dao.findById(id) == null) { out.write(respuesta(false, "Ejercicio no encontrado")); return; }
            boolean activo = "true".equals(request.getParameter("activo"));
            boolean ok = fijarActivo(id, activo);
            if (ok) AuditoriaDAO.registrar(request, "ejercicios", "ESTADO", id, activo ? "Ejercicio activado" : "Ejercicio desactivado");
            out.write(respuesta(ok, ok ? (activo ? "Ejercicio activado" : "Ejercicio desactivado")
                                       : "No se pudo cambiar el estado"));
        } catch (Exception ex) {
            LOG.log(Level.SEVERE, "Error cambiando estado de ejercicio", ex);
            out.write(respuesta(false, "Error al cambiar el estado"));
        }
    }

    private void eliminar(HttpServletRequest request, PrintWriter out) {
        try {
            int id = entero(request.getParameter("id"));
            EjercicioModelo e = dao.findById(id);
            if (e == null) { out.write(respuesta(false, "Ejercicio no encontrado")); return; }

            // Si ya se uso en algun plan, no se borra: se desactiva (deja de ofrecerse al generar planes)
            if (usadoEnPlanes(id)) {
                boolean ok = fijarActivo(id, false);
                if (ok) AuditoriaDAO.registrar(request, "ejercicios", "ESTADO", id, "Ejercicio desactivado (ya forma parte de planes)");
                JsonObject r = new JsonObject();
                r.addProperty("success", ok);
                r.addProperty("desactivado", ok);
                r.addProperty("mensaje", ok
                        ? "El ejercicio ya forma parte de planes existentes, por eso se desactivó en lugar de eliminarse"
                        : "No se pudo desactivar el ejercicio");
                out.write(gson.toJson(r));
                return;
            }
            boolean ok = dao.eliminar(id);
            if (ok) AuditoriaDAO.registrar(request, "ejercicios", "ELIMINAR", id, "Ejercicio eliminado: " + e.getNombre());
            out.write(respuesta(ok, ok ? "Ejercicio eliminado" : "No se pudo eliminar el ejercicio"));
        } catch (Exception ex) {
            LOG.log(Level.SEVERE, "Error eliminando ejercicio", ex);
            out.write(respuesta(false, "Error al eliminar el ejercicio"));
        }
    }

    private boolean fijarActivo(int id, boolean activo) throws SQLException {
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement("UPDATE ejercicios SET activo = ? WHERE id_ejercicio = ?")) {
            ps.setBoolean(1, activo);
            ps.setInt(2, id);
            return ps.executeUpdate() > 0;
        }
    }

    /** Valores permitidos de nivel y objetivo, leidos de los tipos ENUM de la base. */
    private JsonObject opciones() {
        JsonObject r = new JsonObject();
        r.add("nivel", valoresEnum("nivel_tipo", new String[]{"PRINCIPIANTE", "INTERMEDIO", "AVANZADO"}));
        r.add("objetivo", valoresEnum("objetivo_tipo", new String[]{"GANAR_MUSCULO", "BAJAR_PESO", "MANTENIMIENTO"}));
        return r;
    }

    private JsonArray valoresEnum(String tipo, String[] porDefecto) {
        JsonArray arr = new JsonArray();
        // el nombre del tipo es una constante interna (no viene del usuario)
        String sql = "SELECT unnest(enum_range(NULL::" + tipo + "))::text";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) arr.add(rs.getString(1));
        } catch (Exception ex) {
            LOG.log(Level.WARNING, "No se pudo leer el tipo " + tipo + "; se usan valores por defecto", ex);
            arr = new JsonArray();
        }
        if (arr.size() == 0) for (String v : porDefecto) arr.add(v);
        return arr;
    }

    private static void setTextoONull(PreparedStatement ps, int i, String v) throws SQLException {
        String t = vacioANull(v);
        if (t == null) ps.setNull(i, Types.VARCHAR); else ps.setString(i, t);
    }

    /** true si el ejercicio figura en algun plan. Ante cualquier duda devuelve true (se desactiva, no se borra). */
    private boolean usadoEnPlanes(int id) {
        String sql = "SELECT COUNT(*) FROM detalle_plan_entrenamiento WHERE id_ejercicio = ?";
        try (Connection con = Conexion.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (Exception ex) {
            LOG.log(Level.WARNING, "No se pudo verificar el uso del ejercicio " + id + "; se desactivará", ex);
            return true;
        }
    }

    // Utilidades

    private void prepararJSON(HttpServletResponse response) {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
    }

    private String respuesta(boolean ok, String mensaje) {
        JsonObject r = new JsonObject();
        r.addProperty("success", ok);
        r.addProperty("mensaje", mensaje);
        return gson.toJson(r);
    }

    private static String texto(String v) { return v == null ? "" : v.trim(); }

    private static String vacioANull(String v) {
        return (v == null || v.trim().isEmpty()) ? null : v.trim();
    }

    private static int entero(String v) {
        try { return Integer.parseInt(texto(v)); } catch (NumberFormatException e) { return 0; }
    }
}
