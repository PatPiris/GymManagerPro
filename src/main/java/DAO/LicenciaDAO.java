package DAO;

import modelo.LicenciaModelo;
import util.Licencia;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Acceso a la tabla licencia. La tabla se crea sola la primera vez que se usa,
 * así que el sistema funciona aunque no se haya ejecutado el script SQL.
 */
public class LicenciaDAO {

    private static final Logger LOG = Logger.getLogger(LicenciaDAO.class.getName());
    private static final long VIGENCIA_CACHE_MS = 30_000;

    private static volatile LicenciaModelo cache;
    private static volatile long cacheHasta = 0;
    private static volatile boolean tablaLista = false;

    /** Licencia actual (con una pequeña caché para no consultar la base en cada petición). */
    public LicenciaModelo obtener() {
        long ahora = System.currentTimeMillis();
        LicenciaModelo c = cache;
        if (c != null && ahora < cacheHasta) return c;

        LicenciaModelo lic = new LicenciaModelo();
        try (Connection con = Conexion.getConnection()) {
            asegurarTabla(con);
            try (Statement st = con.createStatement();
                 ResultSet rs = st.executeQuery(
                         "SELECT tipo, clave, titular, fecha_vencimiento, fecha_activacion FROM licencia WHERE id = 1")) {
                if (rs.next()) {
                    lic.setTipo(rs.getString("tipo"));
                    lic.setClave(rs.getString("clave"));
                    lic.setTitular(rs.getString("titular"));
                    Date v = rs.getDate("fecha_vencimiento");
                    lic.setVencimiento(v != null ? v.toLocalDate() : null);
                    lic.setFechaActivacion(rs.getTimestamp("fecha_activacion"));
                }
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error leyendo la licencia", e);
        }
        cache = lic;
        cacheHasta = ahora + VIGENCIA_CACHE_MS;
        return lic;
    }

    /** Guarda (o reemplaza) la licencia activada. */
    public boolean activar(String clave, Licencia.Datos datos, String titular) {
        String sql = "INSERT INTO licencia (id, tipo, clave, titular, fecha_vencimiento, fecha_activacion) "
                   + "VALUES (1, ?, ?, ?, ?, now()) "
                   + "ON CONFLICT (id) DO UPDATE SET tipo = EXCLUDED.tipo, clave = EXCLUDED.clave, "
                   + "titular = EXCLUDED.titular, fecha_vencimiento = EXCLUDED.fecha_vencimiento, "
                   + "fecha_activacion = now()";
        try (Connection con = Conexion.getConnection()) {
            asegurarTabla(con);
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setString(1, datos.tipo);
                ps.setString(2, clave.trim().toUpperCase());
                ps.setString(3, titular);
                ps.setDate(4, Date.valueOf(datos.vencimiento));
                ps.executeUpdate();
            }
            invalidarCache();
            return true;
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error activando la licencia", e);
            return false;
        }
    }

    /** Quita la licencia: el sistema vuelve a los límites de la demostración. */
    public boolean quitar() {
        try (Connection con = Conexion.getConnection()) {
            asegurarTabla(con);
            try (Statement st = con.createStatement()) {
                st.executeUpdate("DELETE FROM licencia WHERE id = 1");
            }
            invalidarCache();
            return true;
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error quitando la licencia", e);
            return false;
        }
    }

    public int contarAlumnosActivos() {
        return contar("SELECT COUNT(*) FROM alumnos WHERE activo = true");
    }

    public int contarUsuarios() {
        return contar("SELECT COUNT(*) FROM usuarios");
    }

    private int contar(String sql) {
        try (Connection con = Conexion.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error contando registros para la licencia", e);
            return 0;
        }
    }

    public static void invalidarCache() {
        cache = null;
        cacheHasta = 0;
    }

    private static void asegurarTabla(Connection con) throws SQLException {
        if (tablaLista) return;
        try (Statement st = con.createStatement()) {
            st.execute("CREATE TABLE IF NOT EXISTS licencia ("
                     + "id integer PRIMARY KEY CHECK (id = 1), "
                     + "tipo varchar(20) NOT NULL, "
                     + "clave varchar(60) NOT NULL, "
                     + "titular varchar(120), "
                     + "fecha_vencimiento date NOT NULL, "
                     + "fecha_activacion timestamp NOT NULL DEFAULT now())");
        }
        tablaLista = true;
    }
}
