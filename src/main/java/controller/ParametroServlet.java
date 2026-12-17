package controller;

import DAO.AuditoriaDAO;
import DAO.ConceptoPagoDAO;
import DAO.Conexion;
import DAO.ReglaIaDAO;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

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
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Parametros generales del sistema (RF-019). Solo ADMIN (lo resuelve RolFilter).
 *
 * Reune tres grupos de configuracion:
 *   - Parametros generales (tabla parametros_generales: datos del gimnasio, dias de aviso...)
 *   - Reglas nutricionales de la IA (tabla reglas_ia)            -> RNF-024
 *   - Conceptos de pago (tabla conceptos_pago)
 *
 *   GET  ?action=params | reglas | opciones-reglas | conceptos
 *   POST action=params-guardar                (clave=valor de cada parametro existente)
 *        action=regla-guardar | regla-estado | regla-eliminar
 *        action=concepto-guardar | concepto-estado
 */
@WebServlet("/ParametroServlet")
public class ParametroServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(ParametroServlet.class.getName());
    private final Gson gson = new Gson();
    private final ReglaIaDAO reglaDAO = new ReglaIaDAO();
    private final ConceptoPagoDAO conceptoDAO = new ConceptoPagoDAO();

    // GET

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        prepararJSON(response);
        String action = texto(request.getParameter("action"));
        try (PrintWriter out = response.getWriter()) {
            switch (action) {
                case "params":          out.write(gson.toJson(listarParametros()));                 break;
                case "reglas":          out.write(gson.toJson(reglaDAO.listar()));                  break;
                case "opciones-reglas": out.write(gson.toJson(objetivos()));                        break;
                case "conceptos":       out.write(gson.toJson(conceptoDAO.listarTodos()));          break;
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
                case "params-guardar":    guardarParametros(request, out); break;
                case "regla-guardar":     guardarRegla(request, out);      break;
                case "regla-estado":      estadoRegla(request, out);       break;
                case "regla-eliminar":    eliminarRegla(request, out);     break;
                case "concepto-guardar":  guardarConcepto(request, out);   break;
                case "concepto-estado":   estadoConcepto(request, out);    break;
                default:
                    response.setStatus(400);
                    out.write(respuesta(false, "Acción no válida"));
            }
        }
    }

    //  PARAMETROS GENERALES

    private JsonArray listarParametros() {
        JsonArray arr = new JsonArray();
        String sql = "SELECT clave, valor, descripcion, grupo, tipo, minimo, maximo, obligatorio "
                   + "FROM parametros_generales ORDER BY orden, clave";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                JsonObject o = new JsonObject();
                o.addProperty("clave", rs.getString("clave"));
                o.addProperty("valor", rs.getString("valor") == null ? "" : rs.getString("valor"));
                o.addProperty("descripcion", rs.getString("descripcion"));
                o.addProperty("grupo", rs.getString("grupo"));
                o.addProperty("tipo", rs.getString("tipo"));
                int mn = rs.getInt("minimo"); if (!rs.wasNull()) o.addProperty("minimo", mn);
                int mx = rs.getInt("maximo"); if (!rs.wasNull()) o.addProperty("maximo", mx);
                o.addProperty("obligatorio", rs.getBoolean("obligatorio"));
                arr.add(o);
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error leyendo parametros_generales (¿se ejecutó el script SQL?)", e);
        }
        return arr;
    }

    /** Valida y guarda todos los parametros enviados (solo claves que ya existen en la tabla). */
    private void guardarParametros(HttpServletRequest request, PrintWriter out) {
        try (Connection con = Conexion.getConnection()) {
            con.setAutoCommit(false);
            try {
                String sel = "SELECT clave, descripcion, tipo, minimo, maximo, obligatorio FROM parametros_generales";
                try (PreparedStatement ps = con.prepareStatement(sel); ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String clave = rs.getString("clave");
                        String enviado = request.getParameter("p_" + clave);
                        if (enviado == null) continue;                       // no vino: no se toca
                        String valor = enviado.trim();
                        String desc = rs.getString("descripcion");
                        String error = validar(valor, rs.getString("tipo"),
                                (Integer) rs.getObject("minimo"), (Integer) rs.getObject("maximo"),
                                rs.getBoolean("obligatorio"), desc);
                        if (error != null) { con.rollback(); out.write(respuesta(false, error)); return; }
                        try (PreparedStatement up = con.prepareStatement(
                                "UPDATE parametros_generales SET valor = ?, actualizado = NOW() WHERE clave = ?")) {
                            up.setString(1, valor);
                            up.setString(2, clave);
                            up.executeUpdate();
                        }
                    }
                }
                con.commit();
                AuditoriaDAO.registrar(request, "parametros_generales", "EDITAR", null, "Parámetros generales actualizados");
                out.write(respuesta(true, "Parámetros guardados"));
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        } catch (Exception ex) {
            LOG.log(Level.SEVERE, "Error guardando parametros", ex);
            out.write(respuesta(false, "Error al guardar los parámetros"));
        }
    }

    private static String validar(String valor, String tipo, Integer min, Integer max, boolean obligatorio, String desc) {
        if (valor.isEmpty()) return obligatorio ? "Completá: " + desc : null;
        if (valor.length() > 255) return "El valor de «" + desc + "» es demasiado largo";
        if ("ENTERO".equals(tipo)) {
            int n;
            try { n = Integer.parseInt(valor); } catch (NumberFormatException e) { return "«" + desc + "» debe ser un número entero"; }
            if (min != null && n < min) return "«" + desc + "» no puede ser menor a " + min;
            if (max != null && n > max) return "«" + desc + "» no puede ser mayor a " + max;
        } else if ("EMAIL".equals(tipo)) {
            if (!valor.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) return "«" + desc + "» no es un correo válido";
        }
        return null;
    }

    //  REGLAS NUTRICIONALES DE LA IA  (tabla reglas_ia)

    /** Valores del ENUM objetivo_tipo, leidos de la base. */
    private JsonArray objetivos() {
        JsonArray arr = new JsonArray();
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT unnest(enum_range(NULL::objetivo_tipo))::text");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) arr.add(rs.getString(1));
        } catch (Exception ex) {
            LOG.log(Level.WARNING, "No se pudo leer objetivo_tipo; se usan valores por defecto", ex);
            arr = new JsonArray();
        }
        if (arr.size() == 0) { arr.add("BAJAR_PESO"); arr.add("GANAR_MUSCULO"); arr.add("MANTENIMIENTO"); }
        return arr;
    }

    private void guardarRegla(HttpServletRequest request, PrintWriter out) {
        try {
            int id = entero(request.getParameter("id"));
            String nombre   = texto(request.getParameter("nombre"));
            String objetivo = texto(request.getParameter("objetivo"));
            String desc     = texto(request.getParameter("descripcion"));
            BigDecimal factor = decimal(request.getParameter("factorCalorias"));
            BigDecimal prot   = decimal(request.getParameter("proteinasPorKg"));
            BigDecimal carb   = decimal(request.getParameter("carbosPorKg"));
            BigDecimal gras   = decimal(request.getParameter("grasasPorKg"));
            int prioridad = entero(request.getParameter("prioridad"));
            boolean activa = !"false".equals(request.getParameter("activa"));

            if (nombre.isEmpty())      { out.write(respuesta(false, "Ingresá el nombre de la regla")); return; }
            if (nombre.length() > 100) { out.write(respuesta(false, "El nombre es demasiado largo (máximo 100 caracteres)")); return; }
            if (objetivo.isEmpty())    { out.write(respuesta(false, "Elegí el objetivo")); return; }
            if (factor == null || factor.compareTo(new BigDecimal("0.5")) < 0 || factor.compareTo(new BigDecimal("2.5")) > 0) {
                out.write(respuesta(false, "El factor de calorías debe estar entre 0,5 y 2,5 (1,00 = mantener las calorías basales)")); return;
            }
            if (!enRango(prot) || !enRango(carb) || !enRango(gras)) {
                out.write(respuesta(false, "Proteínas, carbohidratos y grasas por kg deben ser números entre 0 y 10")); return;
            }
            if (prioridad < 1) prioridad = 1;

            try (Connection con = Conexion.getConnection()) {
                try (PreparedStatement ps = con.prepareStatement(
                        "SELECT 1 FROM reglas_ia WHERE LOWER(nombre_regla) = LOWER(?) AND id_regla <> ?")) {
                    ps.setString(1, nombre);
                    ps.setInt(2, id);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) { out.write(respuesta(false, "Ya existe una regla con ese nombre")); return; }
                    }
                }
                // objetivo es un ENUM de PostgreSQL: se castea de forma explicita
                String sql = (id > 0)
                    ? "UPDATE reglas_ia SET nombre_regla=?, descripcion=?, objetivo=?::objetivo_tipo, factor_calorias=?, "
                    + "proteinas_por_kg=?, carbos_por_kg=?, grasas_por_kg=?, dias_activa=?, prioridad=? WHERE id_regla=?"
                    : "INSERT INTO reglas_ia (nombre_regla, descripcion, objetivo, factor_calorias, proteinas_por_kg, "
                    + "carbos_por_kg, grasas_por_kg, dias_activa, prioridad) VALUES (?, ?, ?::objetivo_tipo, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setString(1, nombre);
                    if (desc.isEmpty()) ps.setNull(2, Types.VARCHAR); else ps.setString(2, desc);
                    ps.setString(3, objetivo);
                    ps.setBigDecimal(4, factor);
                    ps.setBigDecimal(5, prot);
                    ps.setBigDecimal(6, carb);
                    ps.setBigDecimal(7, gras);
                    ps.setBoolean(8, activa);
                    ps.setInt(9, prioridad);
                    if (id > 0) ps.setInt(10, id);
                    boolean ok = ps.executeUpdate() > 0;
                    if (ok) AuditoriaDAO.registrar(request, "reglas_ia", id > 0 ? "EDITAR" : "CREAR", id > 0 ? id : null, "Regla IA: " + nombre + " (" + objetivo + ")");
                    out.write(respuesta(ok, ok ? (id > 0 ? "Regla actualizada" : "Regla creada") : "No se pudo guardar la regla"));
                }
            } catch (SQLException sx) {
                if ("22P02".equals(sx.getSQLState())) out.write(respuesta(false, "El objetivo elegido no está permitido en la base de datos"));
                else throw sx;
            }
        } catch (Exception ex) {
            LOG.log(Level.SEVERE, "Error guardando regla IA", ex);
            out.write(respuesta(false, "Error al guardar la regla"));
        }
    }

    private void estadoRegla(HttpServletRequest request, PrintWriter out) {
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement("UPDATE reglas_ia SET dias_activa = ? WHERE id_regla = ?")) {
            boolean activa = "true".equals(request.getParameter("activa"));
            ps.setBoolean(1, activa);
            ps.setInt(2, entero(request.getParameter("id")));
            boolean ok = ps.executeUpdate() > 0;
            if (ok) AuditoriaDAO.registrar(request, "reglas_ia", "ESTADO", entero(request.getParameter("id")), activa ? "Regla IA activada" : "Regla IA desactivada");
            out.write(respuesta(ok, ok ? (activa ? "Regla activada" : "Regla desactivada") : "Regla no encontrada"));
        } catch (Exception ex) {
            LOG.log(Level.SEVERE, "Error cambiando estado de regla IA", ex);
            out.write(respuesta(false, "Error al cambiar el estado"));
        }
    }

    private void eliminarRegla(HttpServletRequest request, PrintWriter out) {
        try (Connection con = Conexion.getConnection()) {
            int id = entero(request.getParameter("id"));
            // no se permite borrar la unica regla de un objetivo: la IA quedaria sin reglas y usaria valores por defecto
            String chk = "SELECT COUNT(*) FROM reglas_ia WHERE objetivo = (SELECT objetivo FROM reglas_ia WHERE id_regla = ?)";
            try (PreparedStatement ps = con.prepareStatement(chk)) {
                ps.setInt(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next() && rs.getInt(1) <= 1) {
                        out.write(respuesta(false, "Es la única regla de ese objetivo: la IA se quedaría sin reglas. Creá otra antes o editá esta."));
                        return;
                    }
                }
            }
            try (PreparedStatement ps = con.prepareStatement("DELETE FROM reglas_ia WHERE id_regla = ?")) {
                ps.setInt(1, id);
                boolean ok = ps.executeUpdate() > 0;
                if (ok) AuditoriaDAO.registrar(request, "reglas_ia", "ELIMINAR", id, "Regla IA eliminada");
                out.write(respuesta(ok, ok ? "Regla eliminada" : "Regla no encontrada"));
            }
        } catch (SQLException sx) {
            if ("23503".equals(sx.getSQLState())) out.write(respuesta(false, "La regla está en uso; desactivala en lugar de eliminarla"));
            else { LOG.log(Level.SEVERE, "Error eliminando regla IA", sx); out.write(respuesta(false, "Error al eliminar la regla")); }
        } catch (Exception ex) {
            LOG.log(Level.SEVERE, "Error eliminando regla IA", ex);
            out.write(respuesta(false, "Error al eliminar la regla"));
        }
    }

    //  CONCEPTOS DE PAGO  (tabla conceptos_pago)
    //  No se eliminan: pagos.jsp puede depender de sus codigos. Se desactivan.

    private void guardarConcepto(HttpServletRequest request, PrintWriter out) {
        try {
            int id = entero(request.getParameter("id"));
            String codigo = texto(request.getParameter("codigo")).toUpperCase();
            String nombre = texto(request.getParameter("nombre"));
            String plantilla = texto(request.getParameter("plantillaTexto"));
            int orden = entero(request.getParameter("orden"));
            boolean activo = !"false".equals(request.getParameter("activo"));

            if (nombre.isEmpty())       { out.write(respuesta(false, "Ingresá el nombre del concepto")); return; }
            if (nombre.length() > 60)   { out.write(respuesta(false, "El nombre es demasiado largo (máximo 60 caracteres)")); return; }
            if (plantilla.length() > 150) { out.write(respuesta(false, "La plantilla es demasiado larga (máximo 150 caracteres)")); return; }
            if (id == 0 && !codigo.matches("^[A-Z0-9_]{2,30}$")) {
                out.write(respuesta(false, "El código debe tener entre 2 y 30 caracteres: letras, números o guion bajo (ej: CUOTA_SEMANAL)")); return;
            }
            try (Connection con = Conexion.getConnection()) {
                if (id == 0) {
                    try (PreparedStatement ps = con.prepareStatement("SELECT 1 FROM conceptos_pago WHERE codigo = ?")) {
                        ps.setString(1, codigo);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (rs.next()) { out.write(respuesta(false, "Ya existe un concepto con ese código")); return; }
                        }
                    }
                }
                // el codigo no se modifica al editar (otros modulos pueden usarlo)
                String sql = (id > 0)
                    ? "UPDATE conceptos_pago SET nombre=?, plantilla_texto=?, orden=?, activo=? WHERE id_concepto=?"
                    : "INSERT INTO conceptos_pago (nombre, plantilla_texto, orden, activo, codigo) VALUES (?, ?, ?, ?, ?)";
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setString(1, nombre);
                    if (plantilla.isEmpty()) ps.setNull(2, Types.VARCHAR); else ps.setString(2, plantilla);
                    ps.setInt(3, orden);
                    ps.setBoolean(4, activo);
                    if (id > 0) ps.setInt(5, id); else ps.setString(5, codigo);
                    boolean ok = ps.executeUpdate() > 0;
                    if (ok) AuditoriaDAO.registrar(request, "conceptos_pago", id > 0 ? "EDITAR" : "CREAR", id > 0 ? id : null, "Concepto de pago: " + nombre);
                    out.write(respuesta(ok, ok ? (id > 0 ? "Concepto actualizado" : "Concepto creado") : "No se pudo guardar el concepto"));
                }
            }
        } catch (Exception ex) {
            LOG.log(Level.SEVERE, "Error guardando concepto de pago", ex);
            out.write(respuesta(false, "Error al guardar el concepto"));
        }
    }

    private void estadoConcepto(HttpServletRequest request, PrintWriter out) {
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement("UPDATE conceptos_pago SET activo = ? WHERE id_concepto = ?")) {
            boolean activo = "true".equals(request.getParameter("activo"));
            ps.setBoolean(1, activo);
            ps.setInt(2, entero(request.getParameter("id")));
            boolean ok = ps.executeUpdate() > 0;
            if (ok) AuditoriaDAO.registrar(request, "conceptos_pago", "ESTADO", entero(request.getParameter("id")), activo ? "Concepto activado" : "Concepto desactivado");
            out.write(respuesta(ok, ok ? (activo ? "Concepto activado" : "Concepto desactivado") : "Concepto no encontrado"));
        } catch (Exception ex) {
            LOG.log(Level.SEVERE, "Error cambiando estado de concepto", ex);
            out.write(respuesta(false, "Error al cambiar el estado"));
        }
    }

    // Utilidades

    private static boolean enRango(BigDecimal v) {
        return v != null && v.signum() >= 0 && v.compareTo(BigDecimal.TEN) <= 0;
    }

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

    /** Acepta "1.5" o "1,5". Devuelve null si esta vacio o no es un numero. */
    private static BigDecimal decimal(String v) {
        String t = texto(v).replace(',', '.');
        if (t.isEmpty()) return null;
        try { return new BigDecimal(t); } catch (NumberFormatException e) { return null; }
    }
}
