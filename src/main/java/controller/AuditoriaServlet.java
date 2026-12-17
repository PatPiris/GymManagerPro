package controller;

import DAO.Conexion;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Consulta del registro de auditoria. Solo ADMIN (lo resuelve RolFilter). Solo lectura.
 *
 *   GET ?action=listar&desde=yyyy-MM-dd&hasta=yyyy-MM-dd&accion=X&texto=...&limite=N
 *   GET ?action=acciones     -> acciones distintas registradas (para el filtro)
 */
@WebServlet("/AuditoriaServlet")
public class AuditoriaServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(AuditoriaServlet.class.getName());
    private static final ZoneId ZONA = ZoneId.of("America/Asuncion");
    private final Gson gson = new Gson();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        String action = request.getParameter("action") == null ? "" : request.getParameter("action").trim();
        try (PrintWriter out = response.getWriter()) {
            switch (action) {
                case "listar":   out.write(gson.toJson(listar(request))); break;
                case "acciones": out.write(gson.toJson(acciones()));      break;
                default:
                    response.setStatus(400);
                    JsonObject e = new JsonObject();
                    e.addProperty("error", "Acción no válida");
                    out.write(gson.toJson(e));
            }
        }
    }

    private JsonObject listar(HttpServletRequest request) {
        JsonObject res = new JsonObject();
        JsonArray arr = new JsonArray();

        StringBuilder where = new StringBuilder(" WHERE 1=1");
        List<Object> params = new ArrayList<>();

        LocalDate desde = fecha(request.getParameter("desde"));
        LocalDate hasta = fecha(request.getParameter("hasta"));
        if (desde != null) { where.append(" AND a.fecha >= ?"); params.add(Timestamp.valueOf(desde.atStartOfDay())); }
        if (hasta != null) { where.append(" AND a.fecha < ?");  params.add(Timestamp.valueOf(hasta.plusDays(1).atStartOfDay())); }

        String accion = request.getParameter("accion");
        if (accion != null && !accion.trim().isEmpty()) { where.append(" AND a.accion = ?"); params.add(accion.trim()); }

        String texto = request.getParameter("texto");
        if (texto != null && !texto.trim().isEmpty()) {
            where.append(" AND (LOWER(COALESCE(a.detalle,'')) LIKE ? OR LOWER(a.tabla_afectada) LIKE ? "
                       + "OR LOWER(COALESCE(u.username,'')) LIKE ?)");
            String like = "%" + texto.trim().toLowerCase().replace("%", "").replace("_", "") + "%";
            params.add(like); params.add(like); params.add(like);
        }

        int limite = 300;
        try { limite = Math.max(1, Math.min(1000, Integer.parseInt(request.getParameter("limite")))); } catch (Exception ignorada) { }

        String sql = "SELECT a.id_auditoria, a.fecha, a.id_usuario, u.username, u.nombre, u.apellido, "
                   + "a.tabla_afectada, a.accion, a.id_registro, a.detalle "
                   + "FROM auditoria a LEFT JOIN usuarios u ON u.id_usuario = a.id_usuario"
                   + where + " ORDER BY a.fecha DESC, a.id_auditoria DESC LIMIT " + limite;

        try (Connection con = Conexion.getConnection()) {
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                int i = 1;
                for (Object p : params) ps.setObject(i++, p);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        JsonObject o = new JsonObject();
                        o.addProperty("id", rs.getInt("id_auditoria"));
                        Timestamp f = rs.getTimestamp("fecha");
                        o.addProperty("fecha", f == null ? "" : f.toLocalDateTime().toString().replace('T', ' ').substring(0, 19));
                        String user = rs.getString("username");
                        String nombre = ((nz(rs.getString("nombre")) + " " + nz(rs.getString("apellido"))).trim());
                        o.addProperty("usuario", user == null ? "—" : user);
                        o.addProperty("nombreUsuario", nombre);
                        o.addProperty("tabla", nz(rs.getString("tabla_afectada")));
                        o.addProperty("accion", nz(rs.getString("accion")));
                        int idr = rs.getInt("id_registro");
                        if (!rs.wasNull()) o.addProperty("idRegistro", idr);
                        o.addProperty("detalle", nz(rs.getString("detalle")));
                        arr.add(o);
                    }
                }
            }
            res.add("registros", arr);
            res.add("resumen", resumen(con));
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error consultando auditoría", e);
            res.add("registros", arr);
            res.addProperty("error", "Error al cargar la auditoría");
        }
        return res;
    }

    /** Totales para las tarjetas: ultimas 24 horas y hoy. */
    private JsonObject resumen(Connection con) {
        JsonObject r = new JsonObject();
        String sql = "SELECT "
                   + " COUNT(*) FILTER (WHERE accion = 'LOGIN_FALLIDO' AND fecha >= NOW() - INTERVAL '24 hours') AS fallidos, "
                   + " COUNT(*) FILTER (WHERE accion = 'LOGIN'         AND fecha >= NOW() - INTERVAL '24 hours') AS ingresos, "
                   + " COUNT(*) FILTER (WHERE accion IN ('CREAR','EDITAR','ELIMINAR','ESTADO') AND fecha >= ?) AS cambios_hoy, "
                   + " COUNT(*) AS total FROM auditoria";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(LocalDate.now(ZONA).atStartOfDay()));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    r.addProperty("loginsFallidos24h", rs.getInt("fallidos"));
                    r.addProperty("ingresos24h", rs.getInt("ingresos"));
                    r.addProperty("cambiosHoy", rs.getInt("cambios_hoy"));
                    r.addProperty("total", rs.getInt("total"));
                }
            }
        } catch (Exception e) {
            LOG.log(Level.WARNING, "No se pudo calcular el resumen de auditoría", e);
        }
        return r;
    }

    private JsonArray acciones() {
        JsonArray arr = new JsonArray();
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT DISTINCT accion FROM auditoria WHERE accion IS NOT NULL ORDER BY accion");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) arr.add(rs.getString(1));
        } catch (Exception e) {
            LOG.log(Level.WARNING, "No se pudieron leer las acciones de auditoría", e);
        }
        return arr;
    }

    private static LocalDate fecha(String v) {
        try { return (v == null || v.trim().isEmpty()) ? null : Date.valueOf(v.trim()).toLocalDate(); }
        catch (IllegalArgumentException e) { return null; }
    }

    private static String nz(String s) { return s == null ? "" : s; }
}
