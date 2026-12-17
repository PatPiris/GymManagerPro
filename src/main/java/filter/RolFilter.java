package filter;

import DAO.LicenciaDAO;
import javax.servlet.*;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Filtro de seguridad que valida el rol del usuario logueado contra la
 * matriz de permisos definida para cada servlet/JSP.
 *
 * Matriz de permisos:
 *
 *   Módulo                   | ADMIN | RECEPCION | ENTRENADOR | ALUMNO
 *   -------------------------|-------|-----------|------------|--------
 *   Alumnos (CRUD)           |    Si   |      Si     |   Solo ver   |    No
 *   Personal/Usuarios        |    Si   |      No     |      No      |    No
 *   Pagos                    |    Si   |      Si     |      No      |    No
 *   Planes Entrenamiento     |    Si   |   Solo ver  |      Si      |  Propio
 *   Planes Nutricionales     |    Si   |   Solo ver  |      Si      |  Propio
 *   Evaluaciones Físicas     |    Si   |   Solo ver  |      Si      |  Propio
 *   Ejercicios (catálogo)    |    Si   |      No     |      Si      |    No
 *   Alimentos (catálogo)     |    Si   |      No     |      Si      |    No
 *   Parámetros generales     |    Si   |      No     |      No      |    No
 *   Auditoría                |    Si   |      No     |      No      |    No
 *   Generar con IA           |    Si   |      No     |      Si      |    No
 *   Reportes                 |    Si   |      Si     |      No      |    No
 *   Portal del Alumno        |    No   |      No     |      No      |    Si
 *   Seguimiento diario       |    Si   |      No     |      Si      |  Propio
 */
@WebFilter("/*")
public class RolFilter implements Filter {

    // Acciones consideradas de "solo lectura" — permitidas para roles con acceso limitado
    private static final Set<String> ACCIONES_LECTURA = new HashSet<>();
    static {
        ACCIONES_LECTURA.add("listar");
        ACCIONES_LECTURA.add("list");
        ACCIONES_LECTURA.add("detalle");
        ACCIONES_LECTURA.add("buscar");
        ACCIONES_LECTURA.add("obtener");
        ACCIONES_LECTURA.add("contar");
        ACCIONES_LECTURA.add("resumen");
        ACCIONES_LECTURA.add("estado");
    }

    // Acciones por GET que modifican datos (con licencia vencida también se bloquean)
    private static final Set<String> ACCIONES_ESCRITURA_GET = new HashSet<>();
    static {
        ACCIONES_ESCRITURA_GET.add("eliminar");
        ACCIONES_ESCRITURA_GET.add("anular");
        ACCIONES_ESCRITURA_GET.add("desactivar");
        ACCIONES_ESCRITURA_GET.add("activar");
    }

    // Rutas que siguen funcionando aunque la licencia esté vencida
    private static final Set<String> RUTAS_SIN_BLOQUEO_LICENCIA = new HashSet<>();
    static {
        RUTAS_SIN_BLOQUEO_LICENCIA.add("/LicenciaServlet");
        RUTAS_SIN_BLOQUEO_LICENCIA.add("/LogoutServlet");
        RUTAS_SIN_BLOQUEO_LICENCIA.add("/SeguimientoDiarioServlet");
    }

    private final LicenciaDAO licenciaDAO = new LicenciaDAO();

    // Rutas públicas que no requieren sesión ni validación de rol
    private static final Set<String> RUTAS_PUBLICAS = new HashSet<>();
    static {
        RUTAS_PUBLICAS.add("/index.jsp");
        RUTAS_PUBLICAS.add("/LoginServlet");
        RUTAS_PUBLICAS.add("/acceso-denegado.jsp");
        RUTAS_PUBLICAS.add("/login-qr.jsp");
        RUTAS_PUBLICAS.add("/LoginQRServlet");
        RUTAS_PUBLICAS.add("/MovilServlet");   // API de la app movil (usa su propio token)
    }

    // Prefijos de recursos estáticos que siempre se permiten
    private static final String[] PREFIJOS_ESTATICOS = {
        "/dist/", "/plugins/", "/css/", "/js/", "/img/", "/fonts/", "/imagenes/", "/libs/"
    };

    // Rutas propias del portal del alumno (rol ALUMNO)
    private static final Set<String> RUTAS_PORTAL_ALUMNO = new HashSet<>();
    static {
        RUTAS_PORTAL_ALUMNO.add("/portal-alumno.jsp");
        RUTAS_PORTAL_ALUMNO.add("/PortalAlumnoServlet");
        // El alumno marca su propio seguimiento diario (el servlet valida que sea SU id_alumno)
        RUTAS_PORTAL_ALUMNO.add("/SeguimientoDiarioServlet");
    }

    @Override
    public void init(FilterConfig filterConfig) {}

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest request   = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;

        // UTF-8 para los datos que llegan de los formularios (tildes y ñ). Debe
        // fijarse ANTES de la primera lectura de un parámetro; este filtro corre
        // antes que cualquier servlet y lee 'action' más abajo.
        if (request.getCharacterEncoding() == null) {
            request.setCharacterEncoding("UTF-8");
        }

        String path = request.getServletPath();

        // Recursos estáticos: pasan sin validar
        for (String prefijo : PREFIJOS_ESTATICOS) {
            if (path.startsWith(prefijo)) {
                chain.doFilter(req, res);
                return;
            }
        }

        // Rutas públicas: pasan sin validar sesión
        if (RUTAS_PUBLICAS.contains(path)) {
            chain.doFilter(req, res);
            return;
        }

        HttpSession session = request.getSession(false);
        String rol = (session != null) ? (String) session.getAttribute("rol") : null;

        // Sin sesión activa → redirigir al login
        if (rol == null) {
            response.sendRedirect(request.getContextPath() + "/index.jsp");
            return;
        }

        // Licencia vencida: el sistema queda en modo consulta (no se puede modificar nada)
        if (!"ALUMNO".equals(rol) && esModificacion(request) && !RUTAS_SIN_BLOQUEO_LICENCIA.contains(path)
                && licenciaDAO.obtener().bloqueaEscritura()) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            response.getWriter().write("{\"success\":false,\"error\":\"La licencia está vencida: el sistema está en modo consulta. "
                    + "El administrador debe activar una licencia en Parámetros generales > Licencia.\","
                    + "\"mensaje\":\"La licencia está vencida: el sistema está en modo consulta. "
                    + "El administrador debe activar una licencia en Parámetros generales > Licencia.\"}");
            return;
        }

        // ADMIN tiene acceso total, sin restricciones
        if ("ADMIN".equals(rol)) {
            chain.doFilter(req, res);
            return;
        }

        // ALUMNO: acceso exclusivo a su propio portal
        // Se resuelve antes que evaluarPermiso() porque su matriz de
        // permisos es un caso aparte (no participa del resto de módulos
        // administrativos).
        if ("ALUMNO".equals(rol)) {
            if (RUTAS_PORTAL_ALUMNO.contains(path) || "/LogoutServlet".equals(path)) {
                chain.doFilter(req, res);
            } else if (path.endsWith("Servlet")) {
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                response.setContentType("application/json");
                response.setCharacterEncoding("UTF-8");
                response.getWriter().write("{\"error\":\"No tiene permisos para realizar esta acción\"}");
            } else {
                response.sendRedirect(request.getContextPath() + "/acceso-denegado.jsp");
            }
            return;
        }

        String action = defaultStr(request.getParameter("action"));
        boolean esLectura = ACCIONES_LECTURA.contains(action);

        boolean permitido = evaluarPermiso(path, rol, esLectura);

        if (!permitido) {
            // Si es una petición JSON (servlet), devolver 403 en vez de redirigir
            if (path.endsWith("Servlet")) {
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                response.setContentType("application/json");
                response.setCharacterEncoding("UTF-8");
                response.getWriter().write("{\"error\":\"No tiene permisos para realizar esta acción\"}");
            } else {
                response.sendRedirect(request.getContextPath() + "/acceso-denegado.jsp");
            }
            return;
        }

        chain.doFilter(req, res);
    }

    /** Indica si la petición modifica datos (POST/PUT/DELETE o una acción de baja por GET). */
    private boolean esModificacion(HttpServletRequest request) {
        String metodo = request.getMethod();
        if (!"GET".equalsIgnoreCase(metodo) && !"HEAD".equalsIgnoreCase(metodo)) return true;
        return ACCIONES_ESCRITURA_GET.contains(defaultStr(request.getParameter("action")));
    }

    /**
     * Evalúa si el rol tiene permiso para acceder al path dado.
     * esLectura indica si la acción solicitada es de solo lectura (listar,
     * detalle, buscar, contar, resumen) — relevante para los roles con
     * acceso limitado a "solo ver".
     *
     * NOTA: esta función ya no recibe el rol ALUMNO (se resuelve antes,
     * en doFilter, con su propia rama).
     */
    private boolean evaluarPermiso(String path, String rol, boolean esLectura) {

        // Personal / Usuarios: solo ADMIN
        if (path.contains("UsuarioServlet") || path.contains("usuarios.jsp")
                || path.contains("ParametroServlet") || path.contains("parametros.jsp")
                || path.contains("AuditoriaServlet") || path.contains("auditoria.jsp")
                || path.contains("ConceptoPagoServlet")) {
            return false; // ya se sabe que rol != ADMIN en este punto
        }

        // Licencia: todos pueden ver el estado; activarla o quitarla es solo de ADMIN
        if (path.contains("LicenciaServlet")) {
            return esLectura;
        }

        // Pagos y Reportes: ADMIN y RECEPCION
        if (path.contains("PagoServlet") || path.contains("pagos.jsp")
                || path.contains("ReporteServlet")) {
            return "RECEPCION".equals(rol);
        }

        // Alumnos: ADMIN y RECEPCION con acceso total; ENTRENADOR solo ver
        if (path.contains("AlumnoServlet") || path.contains("alumnos.jsp")) {
            if ("RECEPCION".equals(rol)) return true;
            if ("ENTRENADOR".equals(rol)) return esLectura;
            return false;
        }

        // Generar con IA: ADMIN y ENTRENADOR
        if (path.contains("ia-planes.jsp")
                || path.contains("action=generar-plan-entrenamiento")
                || path.contains("action=generar-plan-nutricional")) {
            return "ENTRENADOR".equals(rol);
        }

        // Planes de Entrenamiento/Nutricionales, Evaluaciones Físicas:
        //     Solo ADMIN y ENTRENADOR tienen acceso. RECEPCION no ve nada
        //     de estos módulos (ni lectura). ────────────────────────────
        if (path.contains("PlanEntrenamientoServlet") || path.contains("planes-entrenamiento.jsp")
                || path.contains("PlanNutricionalServlet") || path.contains("planes-nutricionales.jsp")
                || path.contains("EvaluacionFisicaServlet") || path.contains("evaluaciones-fisicas.jsp")) {
            return "ENTRENADOR".equals(rol);
        }

        // Ejercicios (catálogo): ADMIN y ENTRENADOR
        if (path.contains("EjercicioServlet") || path.contains("ejercicios.jsp")) {
            return "ENTRENADOR".equals(rol);
        }

        // Alimentos (catálogo): ADMIN y ENTRENADOR
        if (path.contains("AlimentoServlet") || path.contains("alimentos.jsp")) {
            return "ENTRENADOR".equals(rol);
        }

        // Seguimiento diario: ADMIN y ENTRENADOR
        if (path.contains("SeguimientoDiarioServlet") || path.contains("seguimiento-diario.jsp")) {
            if ("ENTRENADOR".equals(rol)) return true;
            if ("RECEPCION".equals(rol)) return esLectura;   // solo ver
            return false;
        }

        // Rutas no contempladas explícitamente (dashboard, logout, etc.):
        // se permiten para cualquier rol autenticado.
        return true;
    }

    private static String defaultStr(String v) { return v != null ? v : ""; }

    @Override
    public void destroy() {}
}
