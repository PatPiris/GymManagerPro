package controller;

import DAO.AuditoriaDAO;
import DAO.AlimentoDAO;
import DAO.Conexion;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import modelo.AlimentoModelo;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * ABM de la base de alimentos (RF-017).
 *
 *   GET  ?action=listar            -> todos los alimentos (activos e inactivos)
 *   GET  ?action=buscar&id=N       -> un alimento
 *   GET  ?action=opciones          -> categorias y unidades ya usadas (para los desplegables)
 *   POST action=guardar            -> alta (sin id) o edicion (con id)
 *   POST action=estado&id=N&activo -> activar / desactivar
 *   POST action=eliminar&id=N      -> elimina; si el alimento ya esta usado en algun plan
 *                                     se DESACTIVA en vez de borrarlo.
 *
 * Permisos: los resuelve RolFilter (ADMIN y ENTRENADOR).
 */
@WebServlet("/AlimentoServlet")
public class AlimentoServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(AlimentoServlet.class.getName());
    private final AlimentoDAO dao = new AlimentoDAO();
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
                    AlimentoModelo a = dao.findById(entero(request.getParameter("id")));
                    if (a == null) {
                        response.setStatus(404);
                        out.write(respuesta(false, "Alimento no encontrado"));
                    } else {
                        out.write(gson.toJson(a));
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
                case "guardar":  guardar(request, out);  break;
                case "estado":   estado(request, out);   break;
                case "eliminar": eliminar(request, out); break;
                default:
                    response.setStatus(400);
                    out.write(respuesta(false, "Acción no válida"));
            }
        }
    }

    private void guardar(HttpServletRequest request, PrintWriter out) {
        try {
            int id = entero(request.getParameter("id"));
            String nombre    = texto(request.getParameter("nombre"));
            String categoria = texto(request.getParameter("categoria"));
            String unidad    = texto(request.getParameter("unidadMedida"));

            if (nombre.isEmpty())       { out.write(respuesta(false, "Ingresá el nombre del alimento")); return; }
            if (nombre.length() > 100)  { out.write(respuesta(false, "El nombre es demasiado largo (máximo 100 caracteres)")); return; }
            if (categoria.isEmpty())    { out.write(respuesta(false, "Elegí o escribí la categoría")); return; }
            if (unidad.isEmpty())       unidad = "gramos";

            BigDecimal kcal = decimal(request.getParameter("calorias"));
            BigDecimal prot = decimal(request.getParameter("proteinas"));
            BigDecimal carb = decimal(request.getParameter("carbohidratos"));
            BigDecimal gras = decimal(request.getParameter("grasas"));

            if (kcal == null) { out.write(respuesta(false, "Ingresá las calorías (número)")); return; }
            if (prot == null) { out.write(respuesta(false, "Ingresá las proteínas (número, puede ser 0)")); return; }
            if (carb == null) { out.write(respuesta(false, "Ingresá los carbohidratos (número, puede ser 0)")); return; }
            if (gras == null) { out.write(respuesta(false, "Ingresá las grasas (número, puede ser 0)")); return; }
            if (kcal.signum() < 0 || kcal.compareTo(new BigDecimal("1000")) > 0) {
                out.write(respuesta(false, "Las calorías deben estar entre 0 y 1000")); return;
            }
            BigDecimal tope = new BigDecimal("200");
            if (prot.signum() < 0 || carb.signum() < 0 || gras.signum() < 0
                    || prot.compareTo(tope) > 0 || carb.compareTo(tope) > 0 || gras.compareTo(tope) > 0) {
                out.write(respuesta(false, "Proteínas, carbohidratos y grasas deben estar entre 0 y 200")); return;
            }

            if (existeNombre(nombre, id)) { out.write(respuesta(false, "Ya existe un alimento con ese nombre")); return; }

            boolean activo = !"false".equals(request.getParameter("activo"));

            // categoria y unidad_medida se envian con Types.OTHER: sirve igual si en la base
            // son VARCHAR o si son tipos ENUM de PostgreSQL.
            String sql = (id > 0)
                ? "UPDATE alimentos SET nombre=?, categoria=?, calorias=?, proteinas=?, carbohidratos=?, "
                + "grasas=?, unidad_medida=?, activo=? WHERE id_alimento=?"
                : "INSERT INTO alimentos (nombre, categoria, calorias, proteinas, carbohidratos, grasas, "
                + "unidad_medida, activo) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
            try (Connection con = Conexion.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setString(1, nombre);
                ps.setObject(2, categoria, Types.OTHER);
                ps.setBigDecimal(3, kcal);
                ps.setBigDecimal(4, prot);
                ps.setBigDecimal(5, carb);
                ps.setBigDecimal(6, gras);
                ps.setObject(7, unidad, Types.OTHER);
                ps.setBoolean(8, activo);
                if (id > 0) ps.setInt(9, id);
                boolean ok = ps.executeUpdate() > 0;
                if (ok) AuditoriaDAO.registrar(request, "alimentos", id > 0 ? "EDITAR" : "CREAR", id > 0 ? id : null, "Alimento: " + nombre);
                out.write(respuesta(ok, ok ? (id > 0 ? "Alimento actualizado" : "Alimento creado")
                                           : "No se pudo guardar el alimento"));
            } catch (SQLException sx) {
                if ("22P02".equals(sx.getSQLState())) {   // valor que no pertenece al ENUM
                    out.write(respuesta(false, "La categoría o la unidad elegida no está permitida en la base de datos"));
                } else if ("22003".equals(sx.getSQLState())) {   // numero fuera de rango de la columna
                    out.write(respuesta(false, "Alguno de los valores numéricos es demasiado grande"));
                } else {
                    throw sx;
                }
            }
        } catch (Exception ex) {
            LOG.log(Level.SEVERE, "Error guardando alimento", ex);
            out.write(respuesta(false, "Error al guardar el alimento"));
        }
    }

    private void estado(HttpServletRequest request, PrintWriter out) {
        try {
            int id = entero(request.getParameter("id"));
            if (dao.findById(id) == null) { out.write(respuesta(false, "Alimento no encontrado")); return; }
            boolean activo = "true".equals(request.getParameter("activo"));
            boolean ok = fijarActivo(id, activo);
            if (ok) AuditoriaDAO.registrar(request, "alimentos", "ESTADO", id, activo ? "Alimento activado" : "Alimento desactivado");
            out.write(respuesta(ok, ok ? (activo ? "Alimento activado" : "Alimento desactivado")
                                       : "No se pudo cambiar el estado"));
        } catch (Exception ex) {
            LOG.log(Level.SEVERE, "Error cambiando estado de alimento", ex);
            out.write(respuesta(false, "Error al cambiar el estado"));
        }
    }

    private void eliminar(HttpServletRequest request, PrintWriter out) {
        try {
            int id = entero(request.getParameter("id"));
            if (dao.findById(id) == null) { out.write(respuesta(false, "Alimento no encontrado")); return; }

            if (usadoEnPlanes(id)) { desactivarEnVezDeBorrar(request, id, out); return; }

            try (Connection con = Conexion.getConnection();
                 PreparedStatement ps = con.prepareStatement("DELETE FROM alimentos WHERE id_alimento = ?")) {
                ps.setInt(1, id);
                boolean ok = ps.executeUpdate() > 0;
                if (ok) AuditoriaDAO.registrar(request, "alimentos", "ELIMINAR", id, "Alimento eliminado");
                out.write(respuesta(ok, ok ? "Alimento eliminado" : "No se pudo eliminar el alimento"));
            } catch (SQLException sx) {
                if ("23503".equals(sx.getSQLState())) {   // lo referencia otra tabla
                    desactivarEnVezDeBorrar(request, id, out);
                } else {
                    throw sx;
                }
            }
        } catch (Exception ex) {
            LOG.log(Level.SEVERE, "Error eliminando alimento", ex);
            out.write(respuesta(false, "Error al eliminar el alimento"));
        }
    }

    private void desactivarEnVezDeBorrar(HttpServletRequest request, int id, PrintWriter out) throws SQLException {
        boolean ok = fijarActivo(id, false);
        if (ok) AuditoriaDAO.registrar(request, "alimentos", "ESTADO", id, "Alimento desactivado (ya forma parte de planes)");
        JsonObject r = new JsonObject();
        r.addProperty("success", ok);
        r.addProperty("desactivado", ok);
        r.addProperty("mensaje", ok
                ? "El alimento ya forma parte de planes existentes, por eso se desactivó en lugar de eliminarse"
                : "No se pudo desactivar el alimento");
        out.write(gson.toJson(r));
    }

    private boolean fijarActivo(int id, boolean activo) throws SQLException {
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement("UPDATE alimentos SET activo = ? WHERE id_alimento = ?")) {
            ps.setBoolean(1, activo);
            ps.setInt(2, id);
            return ps.executeUpdate() > 0;
        }
    }

    private boolean existeNombre(String nombre, int idActual) throws SQLException {
        String sql = "SELECT 1 FROM alimentos WHERE LOWER(nombre) = LOWER(?) AND id_alimento <> ?";
        try (Connection con = Conexion.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, nombre);
            ps.setInt(2, idActual);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** Categorias y unidades que ya existen en la tabla, para sugerirlas en el formulario. */
    private JsonObject opciones() {
        JsonObject r = new JsonObject();
        r.add("categorias", distintos("categoria"));
        r.add("unidades", distintos("unidad_medida"));
        return r;
    }

    private JsonArray distintos(String columna) {
        JsonArray arr = new JsonArray();
        // la columna es una constante interna (no viene del usuario)
        String sql = "SELECT DISTINCT " + columna + "::text FROM alimentos WHERE " + columna + " IS NOT NULL ORDER BY 1";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) arr.add(rs.getString(1));
        } catch (Exception ex) {
            LOG.log(Level.WARNING, "No se pudieron leer los valores de " + columna, ex);
        }
        return arr;
    }

    /**
     * true si el alimento figura en algun plan. Busca en el catalogo de PostgreSQL todas las
     * tablas con clave foranea hacia "alimentos" y cuenta las filas que lo usan.
     * Ante cualquier duda devuelve true (se desactiva, no se borra).
     */
    private boolean usadoEnPlanes(int id) {
        String refs = "SELECT c.conrelid::regclass::text, a.attname FROM pg_constraint c "
                    + "JOIN pg_attribute a ON a.attrelid = c.conrelid AND a.attnum = c.conkey[1] "
                    + "WHERE c.contype = 'f' AND c.confrelid = 'alimentos'::regclass AND array_length(c.conkey, 1) = 1";
        try (Connection con = Conexion.getConnection()) {
            List<String[]> tablas = new ArrayList<>();
            try (PreparedStatement ps = con.prepareStatement(refs); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) tablas.add(new String[]{rs.getString(1), rs.getString(2)});
            }
            for (String[] t : tablas) {
                // nombres tomados del catalogo (no del usuario); la columna se entrecomilla
                String sql = "SELECT COUNT(*) FROM " + t[0] + " WHERE \"" + t[1].replace("\"", "\"\"") + "\" = ?";
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setInt(1, id);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next() && rs.getInt(1) > 0) return true;
                    }
                }
            }
            return false;
        } catch (Exception ex) {
            LOG.log(Level.WARNING, "No se pudo verificar el uso del alimento " + id + "; se desactivará", ex);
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

    private static int entero(String v) {
        try { return Integer.parseInt(texto(v)); } catch (NumberFormatException e) { return 0; }
    }

    /** Acepta "12.5" o "12,5". Devuelve null si esta vacio o no es un numero. */
    private static BigDecimal decimal(String v) {
        String t = texto(v).replace(',', '.');
        if (t.isEmpty()) return null;
        try { return new BigDecimal(t); } catch (NumberFormatException e) { return null; }
    }
}
