package DAO;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Conexion a PostgreSQL.
 *
 * Las credenciales no estan escritas en el codigo. Se resuelven en este orden,
 * y gana la primera que aparezca:
 *
 *   1. Variables de entorno: DB_URL, DB_USER, DB_PASSWORD
 *   2. Archivo db.properties en el classpath (WEB-INF/classes)
 *   3. Valores por defecto, solo para la URL y el usuario
 *
 * La contraseña no tiene valor por defecto a proposito: si falta, el sistema
 * avisa con un mensaje claro en lugar de fallar con un error de autenticacion
 * dificil de interpretar.
 */
public class Conexion {

    private static final Logger LOG = Logger.getLogger(Conexion.class.getName());

    private static final String URL_DEFECTO  = "jdbc:postgresql://localhost:5432/gimnasio_db";
    private static final String USER_DEFECTO = "postgres";

    private static final String URL;
    private static final String USER;
    private static final String PASSWORD;

    static {
        try {
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException e) {
            LOG.log(Level.SEVERE, "No se encontro el driver de PostgreSQL", e);
        }

        Properties p = new Properties();
        try (InputStream in = Conexion.class.getResourceAsStream("/db.properties")) {
            if (in != null) {
                p.load(in);
                LOG.info("Credenciales de base de datos leidas de db.properties");
            }
        } catch (IOException e) {
            LOG.log(Level.WARNING, "No se pudo leer db.properties", e);
        }

        URL      = resolver("DB_URL",      p, "db.url",      URL_DEFECTO);
        USER     = resolver("DB_USER",     p, "db.user",     USER_DEFECTO);
        PASSWORD = resolver("DB_PASSWORD", p, "db.password", null);

        LOG.info("Conexion configurada: " + URL + " (usuario " + USER + ")");
    }

    /** Variable de entorno, luego db.properties, luego el valor por defecto. */
    private static String resolver(String variable, Properties p, String clave, String porDefecto) {
        String v = System.getenv(variable);
        if (v != null && !v.trim().isEmpty()) return v.trim();
        v = p.getProperty(clave);
        if (v != null && !v.trim().isEmpty()) return v.trim();
        return porDefecto;
    }

    public static Connection getConnection() throws SQLException {
        if (PASSWORD == null) {
            throw new SQLException("Falta la contraseña de la base de datos. "
                    + "Definir la variable de entorno DB_PASSWORD o crear el archivo "
                    + "db.properties en WEB-INF/classes con la propiedad db.password.");
        }
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}