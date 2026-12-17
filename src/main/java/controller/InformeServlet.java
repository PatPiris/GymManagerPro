package controller;

import DAO.Conexion;
import DAO.SeguimientoDiarioDAO;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.util.JRLoader;
import net.sf.jasperreports.engine.data.JRMapCollectionDataSource;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Informes PDF (JasperReports) de dos clases:
 *
 *  1) ESTANDAR  (informe=estandar, por defecto): plantillas .jrxml fijas en /informes/ (Informe<Proceso>
 *     Resumido|Detallado.jrxml), editables en Jaspersoft Studio. Los filtros elegidos llegan como parametros
 *     (DESDE, HASTA, FILTRO, ...).
 *  2) PERSONALIZADO (informe=personalizado): el usuario tilda los campos que quiere ver, el orden y por que
 *     campo agrupar; la plantilla se genera al vuelo (ver InformeBuilder).
 *
 * Usos:
 *   InformeServlet?accion=opciones                 -> JSON: alumnos, objetivos, niveles, evaluadores
 *   InformeServlet?accion=campos&tipo=pagos        -> JSON: todos los campos disponibles de ese proceso
 *   InformeServlet?tipo=pagos&modo=detallado|resumido[&informe=personalizado&campos=a,b,c]&desde=&hasta=&alumno=&estado=...
 *
 * Toda la logica de filtros y del informe personalizado esta en InformeBuilder.
 * Cada PDF muestra quien lo genero (usuario de la sesion), la fecha/hora, el periodo y los
 * filtros aplicados, y el logo del sistema.
 */
@WebServlet("/InformeServlet")
public class InformeServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(InformeServlet.class.getName());
    private static final Gson GSON = new Gson();
    private static final Set<String> TIPOS = new HashSet<>(Arrays.asList(InformeBuilder.TIPOS));

    @Override
    public void init() throws ServletException {
        // Una sola fuente de verdad para la vigencia de los planes (4 semanas = 28 dias, contando el de asignacion)
        InformeBuilder.DIAS_VIGENCIA = SeguimientoDiarioDAO.DURACION_PLAN_SEMANAS * 7 - 1;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        String rol = session != null ? (String) session.getAttribute("rol") : null;
        if (rol == null) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Sesión no iniciada");
            return;
        }
        if (!("ADMIN".equals(rol) || "RECEPCION".equals(rol) || "ENTRENADOR".equals(rol))) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Su rol no tiene acceso a los informes");
            return;
        }

        String accion = request.getParameter("accion");
        if ("opciones".equals(accion)) { enviarOpciones(response, rol); return; }
        if ("campos".equals(accion))   { enviarCampos(request, response, rol); return; }

        String tipo = request.getParameter("tipo") == null ? "" : request.getParameter("tipo");
        boolean accesos = "accesos".equals(tipo);
        if (!accesos && !TIPOS.contains(tipo)) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Informe no disponible para tipo='" + tipo + "'");
            return;
        }
        if (accesos && "ENTRENADOR".equals(rol)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Su rol no tiene acceso a los informes de accesos");
            return;
        }
        if ("pagos".equals(tipo) && "ENTRENADOR".equals(rol)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Su rol no tiene acceso a los informes de pagos");
            return;
        }

        Map<String, String> p = new HashMap<>();
        for (String k : new String[]{"campos", "desde", "hasta", "alumno", "estado", "dias", "objetivo",
                                     "nivel", "evaluador", "tipoSeg", "agrupar", "calculo", "orden", "dir"}) {
            p.put(k, request.getParameter(k));
        }

        boolean personalizado = "personalizado".equals(request.getParameter("informe")) || accesos;
        String modo = "detallado".equals(request.getParameter("modo")) ? "detallado" : "resumido";
        p.put("modo", modo);

        try (Connection con = Conexion.getConnection()) {
            JasperPrint print;
            String nombrePdf;

            if (personalizado) {
                InformeBuilder.Resultado r = accesos
                        ? InformeAccesos.construir(con, p, quienGenero(session, rol), rutaLogo())
                        : InformeBuilder.construir(con, tipo, p, quienGenero(session, rol), rutaLogo());
                JasperReport reporte = JasperCompileManager.compileReport(
                        new ByteArrayInputStream(r.jrxml.getBytes(StandardCharsets.UTF_8)));
                print = JasperFillManager.fillReport(reporte, r.parametros, new JRMapCollectionDataSource(r.filas));
                nombrePdf = r.nombreArchivo;
            } else {
                InformeBuilder.Estandar e = InformeBuilder.estandar(con, tipo, modo, p, quienGenero(session, rol), rutaLogo());
                File archJrxml  = ubicarPlantilla(e.archivo, "jrxml");
                File archJasper = ubicarPlantilla(e.archivo.replaceAll("(?i)\\.jrxml$", ".jasper"), "jasper");
                if (!archJrxml.exists() && !archJasper.exists()) {
                    LOG.severe("No se encontró la plantilla de informe: " + archJasper + " ni " + archJrxml);
                    response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                            "Plantilla de informe no encontrada en el servidor: " + e.archivo);
                    return;
                }
                JasperReport reporte = cargarPlantilla(archJrxml, archJasper);
                print = JasperFillManager.fillReport(reporte, e.parametros, con);
                nombrePdf = e.nombrePdf;
            }

            // La exportación a PDF la hace la página JSP (WEB-INF/informe-pdf.jsp)
            request.setAttribute("informePrint", print);
            request.setAttribute("informeNombrePdf", nombrePdf);
            request.getRequestDispatcher("/WEB-INF/informe-pdf.jsp").forward(request, response);

        } catch (InformeBuilder.ErrorInforme e) {
            if (!response.isCommitted()) response.sendError(HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error generando informe tipo=" + tipo, e);
            if (!response.isCommitted()) {
                response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                        "Error al generar el informe: " + e.getMessage());
            }
        }
    }

    // Quien genera / logo

    private static String quienGenero(HttpSession session, String rol) {
        Object u = session != null ? session.getAttribute("username") : null;
        String usuario = (u != null && !u.toString().trim().isEmpty()) ? u.toString().trim() : "Desconocido";
        return usuario + " (" + rol + ")";
    }

    private String rutaLogo() {
        String ruta = getServletContext().getRealPath("/imagenes/logo_transparente.png");
        return (ruta != null && new File(ruta).exists()) ? ruta : "";
    }

    // JSON para armar la pantalla

    private void enviarCampos(HttpServletRequest request, HttpServletResponse response, String rol) throws IOException {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        PrintWriter out = response.getWriter();
        JsonObject res = new JsonObject();
        String tipo = request.getParameter("tipo");
        if (tipo == null || !TIPOS.contains(tipo) || ("pagos".equals(tipo) && "ENTRENADOR".equals(rol))) {
            res.addProperty("exito", false);
            res.addProperty("mensaje", "Tipo de informe no disponible");
            out.print(GSON.toJson(res));
            return;
        }
        try (Connection con = Conexion.getConnection()) {
            JsonArray campos = new JsonArray();
            for (InformeBuilder.Campo f : InformeBuilder.catalogo(con, tipo)) {
                JsonObject o = new JsonObject();
                o.addProperty("key", f.key);
                o.addProperty("label", f.label);
                o.addProperty("defecto", f.defecto);
                o.addProperty("agrupable", f.agrupable);
                o.addProperty("numerico", f.numerico);
                campos.add(o);
            }
            res.add("campos", campos);
            res.addProperty("ayudaFecha", InformeBuilder.ayudaFecha(tipo));
            res.addProperty("exito", true);
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error cargando campos del informe " + tipo, e);
            res = new JsonObject();
            res.addProperty("exito", false);
            res.addProperty("mensaje", "No se pudieron cargar los campos: " + e.getMessage());
        }
        out.print(GSON.toJson(res));
        out.flush();
    }

    private void enviarOpciones(HttpServletResponse response, String rol) throws IOException {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        PrintWriter out = response.getWriter();
        JsonObject res = new JsonObject();
        try (Connection con = Conexion.getConnection()) {
            JsonArray alumnos = new JsonArray();
            try (Statement st = con.createStatement();
                 ResultSet rs = st.executeQuery("SELECT id_alumno, nombre || ' ' || apellido AS n FROM alumnos ORDER BY apellido, nombre")) {
                while (rs.next()) {
                    JsonObject o = new JsonObject();
                    o.addProperty("id", rs.getInt(1));
                    o.addProperty("nombre", rs.getString(2));
                    alumnos.add(o);
                }
            }
            res.add("alumnos", alumnos);
            res.add("objetivos", GSON.toJsonTree(valoresEnum(con, "objetivo_tipo",
                    "SELECT DISTINCT objetivo::text FROM alumnos WHERE objetivo IS NOT NULL ORDER BY 1")));
            res.add("niveles", GSON.toJsonTree(valoresEnum(con, "nivel_tipo",
                    "SELECT DISTINCT nivel::text FROM alumnos WHERE nivel IS NOT NULL ORDER BY 1")));
            res.add("evaluadores", GSON.toJsonTree(listarTexto(con,
                    "SELECT DISTINCT evaluador FROM evaluaciones_fisicas WHERE evaluador IS NOT NULL AND evaluador <> '' ORDER BY 1")));
            res.addProperty("puedeVerPagos", !"ENTRENADOR".equals(rol));
            res.addProperty("exito", true);
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error cargando opciones de informes", e);
            res = new JsonObject();
            res.addProperty("exito", false);
            res.addProperty("mensaje", "No se pudieron cargar las opciones de filtro");
        }
        out.print(GSON.toJson(res));
        out.flush();
    }

    /** Valores de un ENUM de Postgres; si no es un enum, usa los valores distintos existentes. */
    private static List<String> valoresEnum(Connection con, String tipoEnum, String sqlFallback) {
        List<String> r = listarTexto(con, "SELECT unnest(enum_range(NULL::" + tipoEnum + "))::text");
        return r.isEmpty() ? listarTexto(con, sqlFallback) : r;
    }

    private static List<String> listarTexto(Connection con, String sql) {
        List<String> lista = new ArrayList<>();
        try (Statement st = con.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                String v = rs.getString(1);
                if (v != null) lista.add(v);
            }
        } catch (Exception e) {
            LOG.log(Level.FINE, "Consulta de opciones sin resultado: " + sql, e);
        }
        return lista;
    }

    // Plantillas compiladas

    /**
     * Busca la plantilla en /informes/<subcarpeta>/ (por ejemplo /informes/jasper/)
     * y, si no esta ahi, directamente en /informes/. Si no la encuentra devuelve la
     * ruta de la subcarpeta, para que el mensaje de error indique donde se esperaba.
     */
    private File ubicarPlantilla(String nombre, String subcarpeta) {
        String enSub  = getServletContext().getRealPath("/informes/" + subcarpeta + "/" + nombre);
        String suelto = getServletContext().getRealPath("/informes/" + nombre);
        if (enSub != null && new File(enSub).exists()) return new File(enSub);
        if (suelto != null && new File(suelto).exists()) return new File(suelto);
        return new File(enSub != null ? enSub : nombre);
    }

    /** Plantillas ya cargadas en memoria, por ruta; se invalidan si el archivo cambia. */
    private static final java.util.Map<String, Object[]> CACHE_PLANTILLAS = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * Devuelve la plantilla lista para llenar. Usa el archivo compilado (.jasper)
     * si existe y no es mas viejo que el .jrxml; si no existe,
     * o no se puede leer (por ejemplo, fue compilado con otra version de
     * JasperReports), compila el .jrxml. El resultado queda en memoria para no
     * compilar en cada pedido.
     */
    private JasperReport cargarPlantilla(File jrxml, File jasper) throws Exception {
        // Si solo esta el .jasper (sin el .jrxml), se usa el .jasper
        boolean usarJasper = jasper.exists() && (!jrxml.exists() || jasper.lastModified() >= jrxml.lastModified());
        File origen = usarJasper ? jasper : jrxml;
        String clave = origen.getAbsolutePath();
        long marca = origen.lastModified();

        Object[] guardado = CACHE_PLANTILLAS.get(clave);
        if (guardado != null && ((Long) guardado[0]) == marca) {
            return (JasperReport) guardado[1];
        }

        JasperReport reporte;
        if (usarJasper) {
            try {
                reporte = (JasperReport) JRLoader.loadObject(jasper);
            } catch (Exception ex) {
                LOG.log(Level.WARNING, "No se pudo leer " + jasper.getName() + "; se compila el .jrxml", ex);
                reporte = JasperCompileManager.compileReport(jrxml.getPath());
            }
        } else {
            reporte = JasperCompileManager.compileReport(jrxml.getPath());
        }
        CACHE_PLANTILLAS.put(clave, new Object[]{marca, reporte});
        return reporte;
    }
}
