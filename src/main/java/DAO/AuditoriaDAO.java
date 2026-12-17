package DAO;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Types;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Registro de auditoria (tabla auditoria): quien hizo que y cuando.
 *
 * Todos los metodos son "a prueba de fallos": si no se puede escribir en la tabla se
 * deja un aviso en el log del servidor, pero nunca se interrumpe la operacion principal.
 *
 * Acciones usadas: LOGIN, LOGOUT, LOGIN_FALLIDO, CREAR, EDITAR, ELIMINAR, ESTADO.
 */
public class AuditoriaDAO {

    private static final Logger LOG = Logger.getLogger(AuditoriaDAO.class.getName());

    /** Registra una accion del usuario que tiene la sesion iniciada. */
    public static void registrar(HttpServletRequest request, String tabla, String accion,
                                 Integer idRegistro, String detalle) {
        Integer idUsuario = null;
        try {
            HttpSession s = request.getSession(false);
            if (s != null && s.getAttribute("idUsuario") instanceof Integer) {
                idUsuario = (Integer) s.getAttribute("idUsuario");
            }
        } catch (Exception ignorada) {
            // sin sesion: se registra sin usuario
        }
        registrar(idUsuario, tabla, accion, idRegistro, detalle);
    }

    /** Registra una accion indicando el usuario (o null si no se conoce). */
    public static void registrar(Integer idUsuario, String tabla, String accion,
                                 Integer idRegistro, String detalle) {
        String sql = "INSERT INTO auditoria (id_usuario, tabla_afectada, accion, id_registro, fecha, detalle) "
                   + "VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP, ?)";
        try (Connection con = Conexion.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            if (idUsuario == null || idUsuario <= 0) ps.setNull(1, Types.INTEGER); else ps.setInt(1, idUsuario);
            ps.setString(2, recortar(tabla, 50));
            ps.setString(3, recortar(accion, 50));
            if (idRegistro == null || idRegistro <= 0) ps.setNull(4, Types.INTEGER); else ps.setInt(4, idRegistro);
            ps.setString(5, recortar(limpiar(detalle), 500));
            ps.executeUpdate();
        } catch (Exception e) {
            LOG.log(Level.WARNING, "No se pudo registrar la auditoría (" + accion + " en " + tabla + ")", e);
        }
    }

    /**
     * Igual que registrar(), pero NO inserta si el mismo usuario ya tiene la misma accion
     * registrada en los ultimos 'segundos' (evita filas repetidas cuando el navegador
     * envia dos veces el mismo formulario, por ejemplo en el login).
     */
    public static void registrarSinRepetir(Integer idUsuario, String tabla, String accion,
                                           Integer idRegistro, String detalle, int segundos) {
        if (idUsuario == null || idUsuario <= 0) {
            registrar(idUsuario, tabla, accion, idRegistro, detalle);
            return;
        }
        String sql = "INSERT INTO auditoria (id_usuario, tabla_afectada, accion, id_registro, fecha, detalle) "
                   + "SELECT ?, ?, ?, ?, CURRENT_TIMESTAMP, ? "
                   + "WHERE NOT EXISTS (SELECT 1 FROM auditoria WHERE id_usuario = ? AND accion = ? "
                   + "AND fecha > CURRENT_TIMESTAMP - (? * INTERVAL '1 second'))";
        try (Connection con = Conexion.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idUsuario);
            ps.setString(2, recortar(tabla, 50));
            ps.setString(3, recortar(accion, 50));
            if (idRegistro == null || idRegistro <= 0) ps.setNull(4, Types.INTEGER); else ps.setInt(4, idRegistro);
            ps.setString(5, recortar(limpiar(detalle), 500));
            ps.setInt(6, idUsuario);
            ps.setString(7, recortar(accion, 50));
            ps.setInt(8, segundos);
            ps.executeUpdate();
        } catch (Exception e) {
            LOG.log(Level.WARNING, "No se pudo registrar la auditoría (" + accion + " en " + tabla + ")", e);
        }
    }

    /** IP del cliente (considera proxy inverso). */
    public static String ip(HttpServletRequest request) {
        String h = request.getHeader("X-Forwarded-For");
        if (h != null && !h.trim().isEmpty()) return h.split(",")[0].trim();
        return request.getRemoteAddr();
    }

    /** Quita saltos de linea y caracteres de control (evita falsear el registro con texto del usuario). */
    public static String limpiar(String t) {
        if (t == null) return null;
        return t.replaceAll("[\\p{Cntrl}]", " ").trim();
    }

    private static String recortar(String t, int max) {
        if (t == null) return null;
        return t.length() > max ? t.substring(0, max) : t;
    }
}
