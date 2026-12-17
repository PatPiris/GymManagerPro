package controller;

import DAO.Conexion;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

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
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Estadisticas generales del sistema para el dashboard.
 *
 *   GET action=ia  -> resumen calculado por la vista v_estadisticas_ia
 *
 * La vista devuelve UNA sola fila con los totales ya agregados, de modo que el
 * dashboard no necesita traerse la lista completa de alumnos para contarlos.
 * Respuesta JSON; ante cualquier error devuelve {"success":false,"error":"..."}.
 */
@WebServlet("/EstadisticaServlet")
public class EstadisticaServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(EstadisticaServlet.class.getName());
    private final Gson gson = new Gson();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        String action = request.getParameter("action") == null ? "ia" : request.getParameter("action");

        try (PrintWriter out = response.getWriter()) {
            if (!"ia".equals(action)) {
                response.setStatus(400);
                error(out, "Acción no válida: " + action);
                return;
            }
            try {
                out.write(gson.toJson(estadisticasIa()));
            } catch (SQLException e) {
                LOG.log(Level.SEVERE, "Error consultando v_estadisticas_ia", e);
                response.setStatus(500);
                error(out, "No se pudieron obtener las estadísticas");
            }
        }
    }

    /** Lee la unica fila de la vista v_estadisticas_ia. */
    private JsonObject estadisticasIa() throws SQLException {
        String sql = "SELECT total_alumnos, alumnos_ganar_musculo, alumnos_bajar_peso, "
                   + "alumnos_mantenimiento, peso_promedio_ganar_musculo, "
                   + "planes_entrenamiento_generados, planes_nutricionales_generados, planes_hoy "
                   + "FROM v_estadisticas_ia";

        JsonObject j = new JsonObject();
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                j.addProperty("success", true);
                j.addProperty("totalAlumnos",                  rs.getInt("total_alumnos"));
                j.addProperty("alumnosGanarMusculo",           rs.getInt("alumnos_ganar_musculo"));
                j.addProperty("alumnosBajarPeso",              rs.getInt("alumnos_bajar_peso"));
                j.addProperty("alumnosMantenimiento",          rs.getInt("alumnos_mantenimiento"));
                java.math.BigDecimal peso = rs.getBigDecimal("peso_promedio_ganar_musculo");
                j.addProperty("pesoPromedioGanarMusculo",      peso == null ? "0" : peso.toPlainString());
                j.addProperty("planesEntrenamientoGenerados",  rs.getInt("planes_entrenamiento_generados"));
                j.addProperty("planesNutricionalesGenerados",  rs.getInt("planes_nutricionales_generados"));
                j.addProperty("planesHoy",                     rs.getInt("planes_hoy"));
            } else {
                // La vista siempre devuelve una fila; si no hay alumnos activos, los totales van en cero.
                j.addProperty("success", true);
                j.addProperty("totalAlumnos", 0);
                j.addProperty("alumnosGanarMusculo", 0);
                j.addProperty("alumnosBajarPeso", 0);
                j.addProperty("alumnosMantenimiento", 0);
                j.addProperty("pesoPromedioGanarMusculo", "0");
                j.addProperty("planesEntrenamientoGenerados", 0);
                j.addProperty("planesNutricionalesGenerados", 0);
                j.addProperty("planesHoy", 0);
            }
        }
        return j;
    }

    private void error(PrintWriter out, String mensaje) {
        JsonObject j = new JsonObject();
        j.addProperty("success", false);
        j.addProperty("error", mensaje);
        out.write(gson.toJson(j));
    }
}
