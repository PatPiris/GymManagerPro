package controller;

import com.itextpdf.io.image.ImageDataFactory;
import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.geom.Rectangle;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfPage;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.kernel.pdf.canvas.PdfCanvas;
import com.itextpdf.layout.Canvas;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.borders.Border;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Image;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.VerticalAlignment;
import com.itextpdf.layout.properties.UnitValue;

import DAO.AlumnoDAO;
import DAO.UsuarioDAO;
import DAO.PlanEntrenamientoDAO;
import DAO.PlanNutricionalDAO;
import DAO.EvaluacionFisicaDAO;

import modelo.AlumnoModelo;
import modelo.UsuarioModelo;
import modelo.PlanEntrenamientoModelo;
import modelo.PlanNutricionalModelo;
import modelo.EvaluacionFisicaModelo;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Servlet centralizado para la generación de reportes PDF generales del sistema.
 * Sin filtros — cada reporte trae todos los registros activos, con la fecha
 * de generación y el usuario que lo generó en el encabezado.
 *
 * Uso:
 *   /ReporteServlet?tipo=alumnos&formato=pdf&usuario=admin
 *   /ReporteServlet?tipo=usuarios&formato=pdf&usuario=admin
 *   /ReporteServlet?tipo=planesEntrenamiento&formato=pdf&usuario=admin
 *   /ReporteServlet?tipo=planesNutricionales&formato=pdf&usuario=admin
 *   /ReporteServlet?tipo=evaluacionesFisicas&formato=pdf&usuario=admin
 */
@WebServlet("/ReporteServlet")
public class ReporteServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(ReporteServlet.class.getName());

    private final AlumnoDAO             alumnoDAO      = new AlumnoDAO();
    private final UsuarioDAO            usuarioDAO     = new UsuarioDAO();
    private final PlanEntrenamientoDAO  planEntDAO     = new PlanEntrenamientoDAO();
    private final PlanNutricionalDAO    planNutDAO     = new PlanNutricionalDAO();
    private final EvaluacionFisicaDAO   evalDAO        = new EvaluacionFisicaDAO();

    /**
     * Formateador de fecha y hora para el encabezado de los reportes.
     * Se usa DateTimeFormatter y no SimpleDateFormat porque el servlet es una
     * única instancia que atiende varias peticiones en paralelo:
     * SimpleDateFormat no es seguro entre hilos y, con usuarios concurrentes,
     * puede devolver una fecha corrupta o lanzar una excepción.
     * DateTimeFormatter es inmutable y sí puede compartirse.
     */
    private static final DateTimeFormatter FMT_FECHA_HORA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    /**
     * Recorre todas las páginas ya generadas y escribe "Página X / Y" al pie
     * de cada una. Debe llamarse DESPUÉS de agregar todo el contenido al
     * Document, pero ANTES de que el try-with-resources lo cierre.
     */
    private void estamparTotalPaginas(PdfDocument pdfDoc) {
        int totalPaginas = pdfDoc.getNumberOfPages();
        for (int i = 1; i <= totalPaginas; i++) {
            PdfPage page = pdfDoc.getPage(i);
            Rectangle pageSize = page.getPageSize();
            PdfCanvas pdfCanvas = new PdfCanvas(page);
            try (Canvas canvas = new Canvas(pdfCanvas, pageSize)) {
                canvas.showTextAligned(
                    new Paragraph("Página " + i + " / " + totalPaginas).setFontSize(8),
                    pageSize.getWidth() - 60, 20, TextAlignment.RIGHT
                );
            }
        }
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String tipo    = request.getParameter("tipo");
        String formato = request.getParameter("formato");
        // Quien genera el reporte: se prioriza el usuario de la sesion.
        // El parametro de la URL queda solo como respaldo si no hay sesion activa.
        HttpSession sesion = request.getSession(false);
        Object uSesion = sesion != null ? sesion.getAttribute("username") : null;
        String usuario = request.getParameter("usuario");
        if (uSesion != null && !uSesion.toString().trim().isEmpty()) usuario = uSesion.toString().trim();
        usuario = (usuario != null && !usuario.isEmpty()) ? usuario : "Desconocido";

        if (tipo == null || !"pdf".equals(formato)) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Parámetros inválidos");
            return;
        }

        try {
            switch (tipo) {
                case "alumnos":
                    generarPDFAlumnos(response, usuario);
                    break;
                case "usuarios":
                    generarPDFUsuarios(response, usuario);
                    break;
                case "planesEntrenamiento":
                    generarPDFPlanesEntrenamiento(response, usuario);
                    break;
                case "planesNutricionales":
                    generarPDFPlanesNutricionales(response, usuario);
                    break;
                case "evaluacionesFisicas":
                    generarPDFEvaluacionesFisicas(response, usuario);
                    break;
                default:
                    response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Tipo de reporte no válido: " + tipo);
            }
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error generando reporte tipo: " + tipo, e);
            if (!response.isCommitted()) {
                response.reset();
                response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Error al generar el reporte");
            }
        }
    }

    // REPORTE: ALUMNOS

    private void generarPDFAlumnos(HttpServletResponse response, String usuario) throws IOException {
        response.setContentType("application/pdf");
        response.setHeader("Content-Disposition", "attachment; filename=alumnos.pdf");

        List<AlumnoModelo> alumnos = alumnoDAO.listar();

        PdfWriter writer = new PdfWriter(response.getOutputStream());
        PdfDocument pdfDoc = new PdfDocument(writer);

        try (Document document = new Document(pdfDoc, PageSize.A4.rotate())) {
            agregarTitulo(document, "Listado de Alumnos - GymManagerPro", usuario);

            float[] columnWidths = {40, 100, 100, 80, 120, 80};
            Table table = new Table(columnWidths);
            table.setWidth(UnitValue.createPercentValue(100));
            agregarEncabezados(table, "ID", "Nombre", "Apellido", "Teléfono", "Email", "Activo");

            for (AlumnoModelo a : alumnos) {
                table.addCell(celda(String.valueOf(a.getIdAlumno())));
                table.addCell(celda(defaultStr(a.getNombre())));
                table.addCell(celda(defaultStr(a.getApellido())));
                table.addCell(celda(defaultStr(a.getTelefono())));
                table.addCell(celda(defaultStr(a.getEmail())));
                table.addCell(celda(a.getActivo() != null && a.getActivo() ? "Sí" : "No"));
            }

            document.add(table);
            agregarPie(document, "Total de alumnos: " + alumnos.size());
            estamparTotalPaginas(pdfDoc);
        }
    }

    // REPORTE: USUARIOS / PERSONAL

    private void generarPDFUsuarios(HttpServletResponse response, String usuario) throws IOException {
        response.setContentType("application/pdf");
        response.setHeader("Content-Disposition", "attachment; filename=usuarios.pdf");

        List<UsuarioModelo> usuarios = usuarioDAO.listar();

        PdfWriter writer = new PdfWriter(response.getOutputStream());
        PdfDocument pdfDoc = new PdfDocument(writer);

        // Hoja horizontal, igual que los demas reportes, para que todos
        // conserven la misma proporcion y el mismo tamaño de letra en pantalla.
        try (Document document = new Document(pdfDoc, PageSize.A4.rotate())) {
            agregarTitulo(document, "Listado de Personal - GymManagerPro", usuario);

            float[] columnWidths = {30, 80, 90, 90, 120, 70, 50};
            Table table = new Table(columnWidths);
            table.setWidth(UnitValue.createPercentValue(100));
            agregarEncabezados(table, "ID", "Usuario", "Nombre", "Apellido", "Email", "Rol", "Activo");

            for (UsuarioModelo u : usuarios) {
                table.addCell(celda(String.valueOf(u.getIdUsuario())));
                table.addCell(celda(defaultStr(u.getUsername())));
                table.addCell(celda(defaultStr(u.getNombre())));
                table.addCell(celda(defaultStr(u.getApellido())));
                table.addCell(celda(defaultStr(u.getEmail())));
                table.addCell(celda(defaultStr(u.getRol())));
                table.addCell(celda(u.isActivo() ? "Sí" : "No"));
            }

            document.add(table);
            agregarPie(document, "Total de usuarios: " + usuarios.size());
            estamparTotalPaginas(pdfDoc);
        }
    }

    // REPORTE: PLANES DE ENTRENAMIENTO

    private void generarPDFPlanesEntrenamiento(HttpServletResponse response, String usuario) throws IOException {
        response.setContentType("application/pdf");
        response.setHeader("Content-Disposition", "attachment; filename=planes_entrenamiento.pdf");

        List<PlanEntrenamientoModelo> planes = planEntDAO.listarActivos();

        PdfWriter writer = new PdfWriter(response.getOutputStream());
        PdfDocument pdfDoc = new PdfDocument(writer);

        try (Document document = new Document(pdfDoc, PageSize.A4.rotate())) {
            agregarTitulo(document, "Planes de Entrenamiento - GymManagerPro", usuario);

            float[] columnWidths = {30, 120, 100, 90, 80, 70, 50};
            Table table = new Table(columnWidths);
            table.setWidth(UnitValue.createPercentValue(100));
            agregarEncabezados(table, "ID", "Alumno", "Objetivo", "Nivel", "Fecha", "IA", "Activo");

            Map<Integer, String> cacheAlumnos = new HashMap<>();

            for (PlanEntrenamientoModelo p : planes) {
                table.addCell(celda(String.valueOf(p.getIdPlanEntrenamiento())));
                table.addCell(celda(nombreAlumno(p.getIdAlumno(), cacheAlumnos)));
                table.addCell(celda(defaultStr(p.getObjetivo())));
                table.addCell(celda(defaultStr(p.getNivel())));
                table.addCell(celda(p.getFechaAsignacion() != null ? p.getFechaAsignacion().toString() : "-"));
                table.addCell(celda(p.isGeneradoPorIa() ? "Sí" : "No"));
                table.addCell(celda(p.isActivo() ? "Sí" : "No"));
            }

            document.add(table);
            agregarPie(document, "Total de planes: " + planes.size());
            estamparTotalPaginas(pdfDoc);
        }
    }

    // REPORTE: PLANES NUTRICIONALES

    private void generarPDFPlanesNutricionales(HttpServletResponse response, String usuario) throws IOException {
        response.setContentType("application/pdf");
        response.setHeader("Content-Disposition", "attachment; filename=planes_nutricionales.pdf");

        List<PlanNutricionalModelo> planes = planNutDAO.listarActivos();

        PdfWriter writer = new PdfWriter(response.getOutputStream());
        PdfDocument pdfDoc = new PdfDocument(writer);

        try (Document document = new Document(pdfDoc, PageSize.A4.rotate())) {
            agregarTitulo(document, "Planes Nutricionales - GymManagerPro", usuario);

            float[] columnWidths = {30, 120, 100, 70, 70, 70, 70, 80};
            Table table = new Table(columnWidths);
            table.setWidth(UnitValue.createPercentValue(100));
            agregarEncabezados(table, "ID", "Alumno", "Objetivo", "Kcal", "Prot(g)", "Carb(g)", "Gras(g)", "Fecha");

            Map<Integer, String> cacheAlumnos = new HashMap<>();

            for (PlanNutricionalModelo p : planes) {
                table.addCell(celda(String.valueOf(p.getIdPlanNutricional())));
                table.addCell(celda(nombreAlumno(p.getIdAlumno(), cacheAlumnos)));
                table.addCell(celda(defaultStr(p.getObjetivo())));
                table.addCell(celda(p.getCaloriasDiarias()  != null ? p.getCaloriasDiarias().toPlainString()  : "0"));
                table.addCell(celda(p.getProteinasDiarias() != null ? p.getProteinasDiarias().toPlainString() : "0"));
                table.addCell(celda(p.getCarbosDiarios()    != null ? p.getCarbosDiarios().toPlainString()    : "0"));
                table.addCell(celda(p.getGrasasDiarias()    != null ? p.getGrasasDiarias().toPlainString()    : "0"));
                table.addCell(celda(p.getFechaAsignacion() != null ? p.getFechaAsignacion().toString() : "-"));
            }

            document.add(table);
            agregarPie(document, "Total de planes: " + planes.size());
            estamparTotalPaginas(pdfDoc);
        }
    }

    // REPORTE: EVALUACIONES FÍSICAS

    private void generarPDFEvaluacionesFisicas(HttpServletResponse response, String usuario) throws IOException {
        response.setContentType("application/pdf");
        response.setHeader("Content-Disposition", "attachment; filename=evaluaciones_fisicas.pdf");

        List<EvaluacionFisicaModelo> evaluaciones = evalDAO.listar();

        PdfWriter writer = new PdfWriter(response.getOutputStream());
        PdfDocument pdfDoc = new PdfDocument(writer);

        try (Document document = new Document(pdfDoc, PageSize.A4.rotate())) {
            agregarTitulo(document, "Evaluaciones Físicas - GymManagerPro", usuario);

            float[] columnWidths = {30, 120, 80, 60, 60, 50, 60, 80, 90};
            Table table = new Table(columnWidths);
            table.setWidth(UnitValue.createPercentValue(100));
            agregarEncabezados(table, "ID", "Alumno", "Fecha", "Peso", "Altura", "IMC", "% Grasa", "M. Musc.", "Evaluador");

            Map<Integer, String> cacheAlumnos = new HashMap<>();

            for (EvaluacionFisicaModelo e : evaluaciones) {
                table.addCell(celda(String.valueOf(e.getIdEvaluacion())));
                table.addCell(celda(nombreAlumno(e.getIdAlumno(), cacheAlumnos)));
                table.addCell(celda(e.getFechaEvaluacion() != null ? e.getFechaEvaluacion().toString() : "-"));
                table.addCell(celda(e.getPeso()   != null ? e.getPeso().toPlainString()   : "-"));
                table.addCell(celda(e.getAltura() != null ? e.getAltura().toPlainString() : "-"));
                table.addCell(celda(e.getImc()    != null ? e.getImc().toPlainString()    : "-"));
                table.addCell(celda(e.getPorcentajeGrasa() != null ? e.getPorcentajeGrasa().toPlainString() : "-"));
                table.addCell(celda(e.getMasaMuscular()    != null ? e.getMasaMuscular().toPlainString()    : "-"));
                table.addCell(celda(defaultStr(e.getEvaluador())));
            }

            document.add(table);
            agregarPie(document, "Total de evaluaciones: " + evaluaciones.size());
            estamparTotalPaginas(pdfDoc);
        }
    }

    // UTILIDADES DE ARMADO DE PDF

    /**
     * Devuelve el nombre completo del alumno, consultando la base una sola vez
     * por alumno dentro de un mismo reporte. Sin este cache, un reporte de N
     * filas dispara N consultas adicionales a la base de datos.
     */
    private String nombreAlumno(int idAlumno, Map<Integer, String> cache) {
        String nombre = cache.get(idAlumno);
        if (nombre == null) {
            AlumnoModelo a = alumnoDAO.findById(idAlumno);
            nombre = (a != null) ? a.getNombreCompleto() : "Alumno #" + idAlumno;
            cache.put(idAlumno, nombre);
        }
        return nombre;
    }

    /** Logo del sistema (Web Pages/imagenes/logo_transparente.png); null si no se encuentra. */
    private Image cargarLogo(float tam) {
        try {
            String ruta = getServletContext().getRealPath("/imagenes/logo_transparente.png");
            if (ruta == null || !new File(ruta).exists()) return null;
            return new Image(ImageDataFactory.create(ruta)).scaleToFit(tam, tam);
        } catch (Exception e) {
            LOG.log(Level.WARNING, "No se pudo cargar el logo para el reporte", e);
            return null;
        }
    }

    private void agregarTitulo(Document document, String texto, String usuario) {
        // Encabezado: logo a la izquierda y titulo centrado
        Table cab = new Table(new float[]{14, 72, 14});
        cab.setWidth(UnitValue.createPercentValue(100));

        Cell celdaLogo = new Cell().setBorder(Border.NO_BORDER).setVerticalAlignment(VerticalAlignment.MIDDLE);
        Image logo = cargarLogo(60);
        if (logo != null) celdaLogo.add(logo);
        cab.addCell(celdaLogo);

        Cell celdaTitulo = new Cell().setBorder(Border.NO_BORDER).setVerticalAlignment(VerticalAlignment.MIDDLE)
                .add(new Paragraph(texto)
                        .setTextAlignment(TextAlignment.CENTER)
                        .setFontSize(18)
                        .setBold()
                        .setMargin(0))
                .add(new Paragraph("Generado: " + LocalDateTime.now().format(FMT_FECHA_HORA) + "   |   Por: " + usuario)
                        .setTextAlignment(TextAlignment.CENTER)
                        .setFontSize(9)
                        .setItalic()
                        .setMargin(0));
        cab.addCell(celdaTitulo);

        cab.addCell(new Cell().setBorder(Border.NO_BORDER));
        document.add(cab);
        document.add(new Paragraph(" "));
    }

    private void agregarEncabezados(Table table, String... encabezados) {
        for (String h : encabezados) {
            table.addHeaderCell(
                new Cell().add(new Paragraph(h).setBold())
                          .setBackgroundColor(ColorConstants.LIGHT_GRAY)
                          .setTextAlignment(TextAlignment.CENTER)
            );
        }
    }

    private void agregarPie(Document document, String texto) {
        document.add(new Paragraph(" "));
        document.add(new Paragraph(texto).setBold().setFontSize(10));
    }

    private Cell celda(String texto) {
        return new Cell().add(new Paragraph(texto != null ? texto : ""));
    }

    private String defaultStr(String v) {
        return v != null ? v : "";
    }
}
