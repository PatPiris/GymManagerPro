package controller;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import com.itextpdf.io.image.ImageDataFactory;
import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.borders.Border;
import com.itextpdf.layout.borders.SolidBorder;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Image;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.element.Text;
import com.itextpdf.layout.properties.HorizontalAlignment;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import com.itextpdf.layout.properties.VerticalAlignment;

import DAO.AlumnoDAO;
import DAO.Conexion;
import DAO.ConceptoPagoDAO;
import DAO.PagoDAO;
import DAO.AuditoriaDAO;
import DAO.TimbradoDAO;
import modelo.AlumnoModelo;
import modelo.ConceptoPagoModelo;
import modelo.PagoModelo;
import modelo.TimbradoModelo;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

@WebServlet("/PagoServlet")
public class PagoServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(PagoServlet.class.getName());
    private final PagoDAO          pagoDAO          = new PagoDAO();
    private final AlumnoDAO        alumnoDAO        = new AlumnoDAO();
    private final TimbradoDAO      timbradoDAO      = new TimbradoDAO();
    private final ConceptoPagoDAO  conceptoPagoDAO  = new ConceptoPagoDAO();
    private final Gson             gson             = new Gson();

    // Datos ficticios del gimnasio para la factura (a modo de ejemplo)
    private static final String GIMNASIO_NOMBRE   = "GymManagerPro S.A.";
    private static final String GIMNASIO_RUC      = "80098765-4";
    private static final String GIMNASIO_DIRECCION= "Av. Mariscal Estigarribia c/ Juan Leopardi, San Lorenzo, Paraguay";
    private static final String GIMNASIO_PUNTO_EXP= "001-001";

    private static final SimpleDateFormat SDF_DDMMYYYY = new SimpleDateFormat("dd/MM/yyyy");

    // GET

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        String action = defaultStr(request.getParameter("action"));

        // La factura se sirve como PDF; el resto responde JSON
        if ("factura".equals(action)) {
            generarFactura(request, response);
            return;
        }

        prepJSON(response);
        try (PrintWriter out = response.getWriter()) {
            switch (action) {
                case "listar":        listar(out);                       break;
                case "buscar":        buscar(out, request, response);   break;
                case "eliminar":      eliminar(out, request, response); break;
                case "cargar-datos":  cargarDatos(out);                 break;
                case "resumen":       resumen(out);                     break;
                case "conceptos":     listarConceptos(out);             break;
                case "vencimientos":  vencimientos(out, response);      break;
                default:
                    response.setStatus(400);
                    error(out, "Acción no válida: " + action);
            }
        }
    }

    // POST

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        prepJSON(response);
        String action = defaultStr(request.getParameter("action"));
        try (PrintWriter out = response.getWriter()) {
            switch (action) {
                case "guardar": guardar(out, request, response); break;
                default:
                    response.setStatus(400);
                    error(out, "Acción POST no válida: " + action);
            }
        }
    }

    // LISTAR

    private void listar(PrintWriter out) {
        try {
            List<PagoModelo> pagos = pagoDAO.listar();
            List<JsonObject> result = new ArrayList<>();
            for (PagoModelo p : pagos) result.add(pagoToJson(p));
            out.write(gson.toJson(result));
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error listando pagos", e);
            out.write("[]");
        }
    }

    // CONCEPTOS DE PAGO (para el desplegable del modal Nuevo/Editar Pago)

    private void listarConceptos(PrintWriter out) {
        try {
            List<ConceptoPagoModelo> conceptos = conceptoPagoDAO.listarActivos();
            JsonArray arr = new JsonArray();
            for (ConceptoPagoModelo c : conceptos) {
                JsonObject obj = new JsonObject();
                obj.addProperty("codigo", c.getCodigo());
                obj.addProperty("nombre", c.getNombre());
                obj.addProperty("plantillaTexto", defaultStr(c.getPlantillaTexto()));
                arr.add(obj);
            }
            out.write(gson.toJson(arr));
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error listando conceptos de pago", e);
            out.write("[]");
        }
    }

    // RESUMEN (para tarjetas del dashboard)

    // VENCIMIENTOS DE TODOS LOS ALUMNOS ACTIVOS

    private void vencimientos(PrintWriter out, HttpServletResponse response) {
        try (Connection con = Conexion.getConnection()) {
            out.write(gson.toJson(VencimientosCuotas.listar(con)));
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error calculando vencimientos", e);
            response.setStatus(500);
            error(out, "No se pudieron calcular los vencimientos");
        }
    }

    private void resumen(PrintWriter out) {
        try {
            JsonObject obj = new JsonObject();
            obj.addProperty("ingresosMes", pagoDAO.totalIngresosMes());
            obj.addProperty("pendientes", pagoDAO.contarPendientes());
            out.write(gson.toJson(obj));
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error obteniendo resumen de pagos", e);
            JsonObject obj = new JsonObject();
            obj.addProperty("ingresosMes", 0);
            obj.addProperty("pendientes", 0);
            out.write(gson.toJson(obj));
        }
    }

    // BUSCAR

    private void buscar(PrintWriter out, HttpServletRequest request, HttpServletResponse response) {
        int id = parsearId(request.getParameter("id"), out, response);
        if (id == -1) return;
        try {
            PagoModelo p = pagoDAO.findById(id);
            if (p == null) {
                response.setStatus(404);
                error(out, "Pago no encontrado");
                return;
            }
            out.write(gson.toJson(pagoToJson(p)));
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error buscando pago ID: " + id, e);
            error(out, "Error al buscar pago");
        }
    }

    // CARGAR DATOS (para el formulario de nuevo pago)

    private void cargarDatos(PrintWriter out) {
        try {
            List<AlumnoModelo> alumnos = alumnoDAO.listar();
            JsonArray arrAlumnos = new JsonArray();
            for (AlumnoModelo a : alumnos) {
                JsonObject obj = new JsonObject();
                obj.addProperty("idAlumno", a.getIdAlumno());
                obj.addProperty("nombre", defaultStr(a.getNombre()));
                obj.addProperty("apellido", defaultStr(a.getApellido()));
                // Fecha de ingreso: el vencimiento de la cuota se calcula a partir de su dia de ingreso
                obj.addProperty("fechaIngreso", a.getFechaIngreso() != null ? a.getFechaIngreso().toString() : "");
                arrAlumnos.add(obj);
            }
            JsonObject resp = new JsonObject();
            resp.add("alumnos", arrAlumnos);
            out.write(gson.toJson(resp));
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error cargando datos para nuevo pago", e);
            out.write("{\"alumnos\":[]}");
        }
    }

    // GUARDAR (INSERT + UPDATE)

    private void guardar(PrintWriter out, HttpServletRequest request, HttpServletResponse response) {
        try {
            String idParam = request.getParameter("id");
            boolean esNuevo = (idParam == null || idParam.isEmpty() || idParam.equals("null") || idParam.equals("0"));

            PagoModelo p = new PagoModelo();
            p.setIdAlumno(parsearInt(request.getParameter("idAlumno")));
            p.setDescripcion(request.getParameter("descripcion"));
            p.setMonto(parsearBD(request.getParameter("monto")));
            p.setMetodoPago(request.getParameter("metodoPago"));
            p.setEstado(request.getParameter("estado"));
            p.setObservaciones(request.getParameter("observaciones"));
            p.setTasaIva(parsearInt(request.getParameter("tasaIva")) > 0 ? parsearInt(request.getParameter("tasaIva")) : 10);

            String fechaPagoStr = request.getParameter("fechaPago");
            if (fechaPagoStr != null && !fechaPagoStr.isEmpty())
                p.setFechaPago(java.sql.Date.valueOf(fechaPagoStr));

            // La fecha de vencimiento es obligatoria: sin ella no se guarda el pago.
            // (Se valida también en el frontend, pero la validación real está acá,
            // para que no se pueda saltear llamando directo al servlet.)
            String fechaVencStr = request.getParameter("fechaVencimiento");
            if (fechaVencStr == null || fechaVencStr.isEmpty()) {
                response.setStatus(400);
                JsonObject resp = new JsonObject();
                resp.addProperty("success", false);
                resp.addProperty("mensaje", "La fecha de vencimiento es obligatoria");
                out.write(gson.toJson(resp));
                return;
            }
            p.setFechaVencimiento(java.sql.Date.valueOf(fechaVencStr));

            JsonObject resp = new JsonObject();

            if (esNuevo) {
                boolean ok = pagoDAO.guardar(p);
                if (ok) AuditoriaDAO.registrar(request, "pagos", "CREAR", p.getIdPago(),
                        "Pago registrado | Alumno ID: " + p.getIdAlumno() + " | Monto: " + p.getMonto() + " | Estado: " + p.getEstado());
                resp.addProperty("success", ok);
                if (ok && "PAGADO".equalsIgnoreCase(p.getEstado())) emitirFacturaSiCorresponde(p.getIdPago());
                if (ok) {
                    resp.addProperty("idPago", p.getIdPago());
                    resp.addProperty("mensaje", "Pago registrado correctamente");
                } else {
                    resp.addProperty("mensaje", "No se pudo registrar el pago");
                }
            } else {
                p.setIdPago(Integer.parseInt(idParam));
                boolean ok = pagoDAO.actualizar(p);
                if (ok) AuditoriaDAO.registrar(request, "pagos", "EDITAR", p.getIdPago(),
                        "Pago actualizado | Alumno ID: " + p.getIdAlumno() + " | Monto: " + p.getMonto() + " | Estado: " + p.getEstado());
                resp.addProperty("success", ok);
                if (ok && "PAGADO".equalsIgnoreCase(p.getEstado())) emitirFacturaSiCorresponde(p.getIdPago());
                resp.addProperty("mensaje", ok ? "Pago actualizado correctamente" : "No se pudo actualizar");
            }

            out.write(gson.toJson(resp));

        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error guardando pago", e);
            response.setStatus(500);
            error(out, "Error al guardar: " + e.getMessage());
        }
    }

    // ELIMINAR

    private void eliminar(PrintWriter out, HttpServletRequest request, HttpServletResponse response) {
        int id = parsearId(request.getParameter("id"), out, response);
        if (id == -1) return;
        try {
            boolean ok = pagoDAO.eliminar(id);
            if (ok) AuditoriaDAO.registrar(request, "pagos", "ELIMINAR", id, "Pago eliminado");
            JsonObject resp = new JsonObject();
            resp.addProperty("success", ok);
            resp.addProperty("mensaje", ok ? "Pago eliminado" : "No se pudo eliminar");
            out.write(gson.toJson(resp));
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error eliminando pago ID: " + id, e);
            error(out, "Error al eliminar");
        }
    }

    // GENERAR FACTURA (PDF con formato paraguayo)

    /** Logo del sistema (Web Pages/imagenes/logo_transparente.png); null si no se encuentra. */
    private Image cargarLogo(float tam) {
        try {
            String ruta = getServletContext().getRealPath("/imagenes/logo_transparente.png");
            if (ruta == null || !new File(ruta).exists()) return null;
            return new Image(ImageDataFactory.create(ruta)).scaleToFit(tam, tam);
        } catch (Exception e) {
            LOG.log(Level.WARNING, "No se pudo cargar el logo para la factura", e);
            return null;
        }
    }

    /** {numero_factura, timbrado} guardados en el pago (cadenas vacias si no hay); null si falla la consulta. */
    private String[] datosFactura(int idPago) {
        String sql = "SELECT numero_factura, timbrado FROM pagos WHERE id_pago = ?";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idPago);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return new String[]{defaultStr(rs.getString(1)).trim(), defaultStr(rs.getString(2)).trim()};
            }
        } catch (Exception e) {
            LOG.log(Level.WARNING, "No se pudieron leer los datos de factura del pago " + idPago, e);
        }
        return null;
    }

    /**
     * Al guardar un pago PAGADO se emite su factura en ese momento (numero + timbrado
     * vigente), asi queda "creada" y se puede volver a ver siempre, aunque el timbrado
     * venza despues. Si no hay un timbrado vigente, el pago se guarda igual y la factura
     * queda pendiente de emitir hasta que se cargue uno vigente.
     */
    private void emitirFacturaSiCorresponde(int idPago) {
        try {
            String[] actual = datosFactura(idPago);
            if (actual != null && !actual[0].isEmpty()) return;               // ya emitida
            TimbradoModelo t = timbradoDAO.obtenerActivo();
            if (t == null || t.estaVencido()) return;                          // sin timbrado vigente
            long siguiente = pagoDAO.siguienteNumeroFactura();
            String numero = GIMNASIO_PUNTO_EXP + "-" + String.format("%07d", siguiente);
            pagoDAO.actualizarNumeroFactura(idPago, numero);
            pagoDAO.actualizarTimbrado(idPago, t.getNumeroTimbrado());
        } catch (Exception e) {
            LOG.log(Level.WARNING, "No se pudo emitir la factura del pago " + idPago, e);
        }
    }

    private void generarFactura(HttpServletRequest request, HttpServletResponse response) throws IOException {
        int idPago = parsearInt(request.getParameter("id"));
        PagoModelo pago = pagoDAO.findById(idPago);

        if (pago == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "Pago no encontrado");
            return;
        }

        // Número de factura: si el pago YA tiene uno asignado, la factura fue
        // generada antes con el timbrado que estaba vigente en ese momento.
        // Esa factura ya emitida debe poder volver a visualizarse siempre, sin
        // importar que el timbrado activo actual haya vencido después: el
        // vencimiento del timbrado no invalida retroactivamente una factura
        // que ya fue emitida.
        // Se leen directo de la base (no del modelo) para no depender de que el DAO los cargue.
        String[] guardada = datosFactura(idPago);
        String numeroFactura = (guardada != null && !guardada[0].isEmpty()) ? guardada[0] : pago.getNumeroFactura();
        String timbradoGuardado = (guardada != null && !guardada[1].isEmpty()) ? guardada[1] : pago.getTimbrado();
        boolean facturaYaGenerada = (numeroFactura != null && !numeroFactura.isEmpty());
        String timbrado;

        if (facturaYaGenerada) {
            // Se reimprime tal cual fue emitida, con el timbrado guardado en
            // el propio pago en el momento de generarla.
            timbrado = defaultStr(timbradoGuardado);
            if (timbrado.isEmpty()) timbrado = "N/D";
        } else {
            // Factura nueva: acá sí se exige un timbrado activo y vigente,
            // porque se está por emitir un comprobante nuevo recién ahora.
            TimbradoModelo timbradoActivo = timbradoDAO.obtenerActivo();
            if (timbradoActivo == null) {
                response.setStatus(HttpServletResponse.SC_CONFLICT); // 409
                response.setContentType("text/plain;charset=UTF-8");
                response.getWriter().write("No hay ningún timbrado configurado. Cargá uno vigente en 'Timbrado' antes de facturar.");
                return;
            }
            if (timbradoActivo.estaVencido()) {
                response.setStatus(HttpServletResponse.SC_CONFLICT); // 409
                response.setContentType("text/plain;charset=UTF-8");
                response.getWriter().write("Esta factura todavía no fue emitida y el timbrado activo (N° " + timbradoActivo.getNumeroTimbrado()
                        + ") está vencido. Cargá un timbrado vigente en 'Timbrado' para poder emitirla. Las facturas ya emitidas se siguen viendo.");
                return;
            }
            timbrado = timbradoActivo.getNumeroTimbrado();

            long siguiente = pagoDAO.siguienteNumeroFactura();
            numeroFactura = GIMNASIO_PUNTO_EXP + "-" + String.format("%07d", siguiente);
            pagoDAO.actualizarNumeroFactura(idPago, numeroFactura);
            pagoDAO.actualizarTimbrado(idPago, timbrado);
        }

        int tasaIva = pago.getTasaIva() != null ? pago.getTasaIva() : 10;

        response.setContentType("application/pdf");
        response.setHeader("Content-Disposition", "inline; filename=factura_" + idPago + ".pdf");

        PdfWriter writer = new PdfWriter(response.getOutputStream());
        PdfDocument pdfDoc = new PdfDocument(writer);

        // Colores reutilizados en toda la factura
        DeviceRgb colorAcento    = new DeviceRgb(0, 90, 60);      // verde oscuro institucional
        DeviceRgb colorFondoTot  = new DeviceRgb(235, 245, 240);  // fondo suave para el total
        DeviceRgb colorFondoRoja = new DeviceRgb(255, 235, 235);  // fondo suave del recuadro FACTURA
        DeviceRgb colorGrisTexto = new DeviceRgb(90, 90, 90);

        try (Document document = new Document(pdfDoc, PageSize.A5)) {
            document.setMargins(18, 18, 18, 18);

            // RECUADRO GENERAL DE TODA LA FACTURA
            // Se dibuja como una tabla de una sola celda que envuelve el resto del
            // contenido, para que toda la hoja tenga un borde tipo "talonario".
            Table marco = new Table(1);
            marco.setWidth(UnitValue.createPercentValue(100));
            Cell celdaMarco = new Cell().setBorder(new SolidBorder(ColorConstants.BLACK, 1)).setPadding(12);

            // ENCABEZADO EMISOR
            Image logo = cargarLogo(46);
            Table headerTable = logo != null ? new Table(new float[]{15, 48, 37}) : new Table(new float[]{62, 38});
            headerTable.setWidth(UnitValue.createPercentValue(100));

            if (logo != null) {
                headerTable.addCell(new Cell()
                        .setBorder(Border.NO_BORDER)
                        .setVerticalAlignment(VerticalAlignment.MIDDLE)
                        .add(logo));
            }

            Cell emisorCell = new Cell()
                    .setBorder(Border.NO_BORDER)
                    .add(new Paragraph(GIMNASIO_NOMBRE).setBold().setFontSize(14).setFontColor(colorAcento))
                    .add(new Paragraph("RUC: " + GIMNASIO_RUC).setFontSize(9))
                    .add(new Paragraph(GIMNASIO_DIRECCION).setFontSize(8).setFontColor(colorGrisTexto))
                    .add(new Paragraph("San Lorenzo, Paraguay").setFontSize(8).setFontColor(colorGrisTexto));
            headerTable.addCell(emisorCell);

            Cell facturaCell = new Cell()
                    .setBorder(new SolidBorder(ColorConstants.RED, 1.2f))
                    .setBackgroundColor(colorFondoRoja)
                    .setPadding(6)
                    .setTextAlignment(TextAlignment.CENTER)
                    .add(new Paragraph("FACTURA").setBold().setFontSize(13).setFontColor(ColorConstants.RED))
                    .add(new Paragraph("N° " + numeroFactura).setBold().setFontSize(10))
                    .add(new Paragraph("Timbrado N° " + timbrado).setFontSize(7.5f));
            headerTable.addCell(facturaCell);

            celdaMarco.add(headerTable);

            // Línea gruesa de acento debajo del encabezado
            celdaMarco.add(new Table(1).setWidth(UnitValue.createPercentValue(100))
                    .addCell(new Cell().setBorder(Border.NO_BORDER)
                            .setBorderBottom(new SolidBorder(colorAcento, 2))
                            .setPaddingBottom(0).setPaddingTop(2)
                            .add(new Paragraph(" ").setFontSize(1))));

            celdaMarco.add(new Paragraph(" ").setFontSize(4));

            // DATOS DEL CLIENTE (dentro de su propio recuadro)
            String nombreCompleto = defaultStr(pago.getNombreAlumno()) + " " + defaultStr(pago.getApellidoAlumno());
            Table clienteTable = new Table(new float[]{55, 45});
            clienteTable.setWidth(UnitValue.createPercentValue(100));
            clienteTable.setBorder(new SolidBorder(ColorConstants.LIGHT_GRAY, 0.75f));
            String fechaVencTexto = pago.getFechaVencimiento() != null
                    ? SDF_DDMMYYYY.format(pago.getFechaVencimiento()) : "-";

            clienteTable.addCell(celdaClienteEtiqueta("Cliente", nombreCompleto.trim()));
            clienteTable.addCell(celdaClienteEtiqueta("Fecha", SDF_DDMMYYYY.format(new Date())));
            clienteTable.addCell(celdaClienteEtiqueta("Documento", defaultStr(pago.getDocumentoAlumno())));
            clienteTable.addCell(celdaClienteEtiqueta("Vencimiento", fechaVencTexto));
            celdaMarco.add(clienteTable);

            celdaMarco.add(new Paragraph(" ").setFontSize(4));

            // DETALLE DEL SERVICIO (con bordes completos, tipo factura real)
            Table detalleTable = new Table(new float[]{10, 50, 25, 15});
            detalleTable.setWidth(UnitValue.createPercentValue(100));
            detalleTable.addHeaderCell(celdaEncabezado("Cant."));
            detalleTable.addHeaderCell(celdaEncabezado("Descripción"));
            detalleTable.addHeaderCell(celdaEncabezado("Importe"));
            detalleTable.addHeaderCell(celdaEncabezado("IVA"));

            detalleTable.addCell(celdaDetalle("1", TextAlignment.CENTER));
            detalleTable.addCell(celdaDetalle(defaultStr(pago.getDescripcion()), TextAlignment.LEFT));
            detalleTable.addCell(celdaDetalle(formatearGuaranies(pago.getMonto()), TextAlignment.RIGHT));
            detalleTable.addCell(celdaDetalle(tasaIva + "%", TextAlignment.CENTER));

            celdaMarco.add(detalleTable);
            celdaMarco.add(new Paragraph(" ").setFontSize(6));

            // TOTALES E IVA (formato paraguayo — 5% o 10% según el pago)
            BigDecimal total = pago.getMonto() != null ? pago.getMonto() : BigDecimal.ZERO;
            BigDecimal totalGravada5  = BigDecimal.ZERO;
            BigDecimal iva5           = BigDecimal.ZERO;
            BigDecimal totalGravada10 = BigDecimal.ZERO;
            BigDecimal iva10          = BigDecimal.ZERO;
            BigDecimal totalExenta    = BigDecimal.ZERO;

            if (tasaIva == 5) {
                totalGravada5 = total.divide(new BigDecimal("1.05"), 0, java.math.RoundingMode.HALF_UP);
                iva5 = total.subtract(totalGravada5);
            } else if (tasaIva == 10) {
                totalGravada10 = total.divide(new BigDecimal("1.10"), 0, java.math.RoundingMode.HALF_UP);
                iva10 = total.subtract(totalGravada10);
            } else {
                totalExenta = total; // tasaIva == 0 → exento
            }

            // Caja de totales: ocupa el 60% del ancho, alineada a la derecha
            Table cajaTotales = new Table(new float[]{55, 45});
            cajaTotales.setWidth(UnitValue.createPercentValue(60));
            cajaTotales.setHorizontalAlignment(HorizontalAlignment.RIGHT);
            cajaTotales.setBorder(new SolidBorder(ColorConstants.LIGHT_GRAY, 0.75f));

            if (totalExenta.signum() > 0) {
                agregarFilaTotal(cajaTotales, "Total Exenta:", totalExenta);
            }
            if (tasaIva == 5) {
                agregarFilaTotal(cajaTotales, "Total Gravada 5%:", totalGravada5);
                agregarFilaTotal(cajaTotales, "IVA 5%:", iva5);
            }
            if (tasaIva == 10) {
                agregarFilaTotal(cajaTotales, "Total Gravada 10%:", totalGravada10);
                agregarFilaTotal(cajaTotales, "IVA 10%:", iva10);
            }

            Cell tituloTotal = new Cell().setBorder(Border.NO_BORDER)
                    .setBackgroundColor(colorFondoTot)
                    .setPadding(5)
                    .add(new Paragraph("TOTAL A PAGAR").setBold().setFontSize(10));
            Cell valorTotal = new Cell().setBorder(Border.NO_BORDER)
                    .setBackgroundColor(colorFondoTot)
                    .setPadding(5)
                    .setTextAlignment(TextAlignment.RIGHT)
                    .add(new Paragraph(formatearGuaranies(total)).setBold().setFontSize(11).setFontColor(colorAcento));
            cajaTotales.addCell(tituloTotal);
            cajaTotales.addCell(valorTotal);

            celdaMarco.add(cajaTotales);
            celdaMarco.add(new Paragraph(" ").setFontSize(8));

            // PIE: método de pago / estado + leyenda
            celdaMarco.add(new Table(1).setWidth(UnitValue.createPercentValue(100))
                    .addCell(new Cell().setBorder(Border.NO_BORDER)
                            .setBorderTop(new SolidBorder(ColorConstants.LIGHT_GRAY, 0.75f))
                            .setPaddingTop(4)
                            .add(new Paragraph("Método de pago: " + defaultStr(pago.getMetodoPago())
                                    + "      |      Estado: " + defaultStr(pago.getEstado()))
                                    .setFontSize(9))));

            celdaMarco.add(new Paragraph("Documento de uso interno — no válido como comprobante fiscal real.")
                    .setFontSize(7).setItalic().setFontColor(ColorConstants.GRAY)
                    .setTextAlignment(TextAlignment.CENTER)
                    .setMarginTop(6));

            marco.addCell(celdaMarco);
            document.add(marco);
        }
    }

    // UTILIDADES DE FACTURA

    private Cell celdaSinBorde(String texto, int fontSize) {
        return new Cell().setBorder(Border.NO_BORDER).add(new Paragraph(texto).setFontSize(fontSize));
    }

    private Cell celdaEncabezado(String texto) {
        return new Cell().setBorder(new SolidBorder(ColorConstants.BLACK, 0.75f))
                .add(new Paragraph(texto).setBold().setFontSize(9))
                .setBackgroundColor(ColorConstants.LIGHT_GRAY)
                .setPadding(4)
                .setTextAlignment(TextAlignment.CENTER);
    }

    private Cell celdaDetalle(String texto, TextAlignment alineacion) {
        return new Cell().setBorder(new SolidBorder(ColorConstants.LIGHT_GRAY, 0.75f))
                .setPadding(5)
                .setTextAlignment(alineacion)
                .setVerticalAlignment(VerticalAlignment.MIDDLE)
                .add(new Paragraph(texto).setFontSize(9));
    }

    private Cell celdaClienteEtiqueta(String etiqueta, String valor) {
        Paragraph p = new Paragraph()
                .add(new Text(etiqueta + ": ").setBold().setFontSize(8.5f).setFontColor(ColorConstants.DARK_GRAY))
                .add(new Text(valor).setFontSize(9));
        return new Cell().setBorder(Border.NO_BORDER).setPadding(5).add(p);
    }

    private void agregarFilaTotal(Table tabla, String etiqueta, BigDecimal valor) {
        Cell c1 = new Cell().setBorder(Border.NO_BORDER).setPadding(4)
                .add(new Paragraph(etiqueta).setFontSize(9));
        Cell c2 = new Cell().setBorder(Border.NO_BORDER).setPadding(4)
                .setTextAlignment(TextAlignment.RIGHT)
                .add(new Paragraph(formatearGuaranies(valor)).setFontSize(9));
        tabla.addCell(c1);
        tabla.addCell(c2);
    }

    private String formatearGuaranies(BigDecimal valor) {
        if (valor == null) valor = BigDecimal.ZERO;
        return "₲ " + String.format("%,d", valor.longValue()).replace(",", ".");
    }

    // Construcción JSON

    private JsonObject pagoToJson(PagoModelo p) {
        JsonObject obj = new JsonObject();
        obj.addProperty("idPago",           p.getIdPago());
        obj.addProperty("idAlumno",         p.getIdAlumno());
        obj.addProperty("nombreAlumno",     defaultStr(p.getNombreAlumno()) + " " + defaultStr(p.getApellidoAlumno()));
        obj.addProperty("documentoAlumno",  defaultStr(p.getDocumentoAlumno()));
        obj.addProperty("descripcion",      defaultStr(p.getDescripcion()));
        obj.addProperty("monto",            p.getMonto() != null ? p.getMonto().toPlainString() : "0");
        obj.addProperty("fechaPago",        p.getFechaPago() != null ? p.getFechaPago().toString() : "");
        obj.addProperty("fechaVencimiento", p.getFechaVencimiento() != null ? p.getFechaVencimiento().toString() : "");
        obj.addProperty("metodoPago",       defaultStr(p.getMetodoPago()));
        obj.addProperty("estado",           defaultStr(p.getEstado()));
        obj.addProperty("numeroFactura",    defaultStr(p.getNumeroFactura()));
        obj.addProperty("timbrado",         defaultStr(p.getTimbrado()));
        obj.addProperty("tasaIva",          p.getTasaIva() != null ? p.getTasaIva() : 10);
        obj.addProperty("observaciones",    defaultStr(p.getObservaciones()));
        return obj;
    }

    // Utilidades generales

    private void prepJSON(HttpServletResponse r) { r.setContentType("application/json"); r.setCharacterEncoding("UTF-8"); }
    private void error(PrintWriter out, String msg) { JsonObject e = new JsonObject(); e.addProperty("error", msg); out.write(gson.toJson(e)); }
    private static String defaultStr(String v) { return v != null ? v : ""; }

    private int parsearId(String p, PrintWriter out, HttpServletResponse response) {
        try { return Integer.parseInt(p); }
        catch (NumberFormatException e) { response.setStatus(400); error(out, "ID inválido"); return -1; }
    }

    private int parsearInt(String v) {
        if (v == null || v.trim().isEmpty()) return 0;
        try { return Integer.parseInt(v.replaceAll("[^0-9]", "")); }
        catch (Exception e) { return 0; }
    }

    private BigDecimal parsearBD(String v) {
        if (v == null || v.trim().isEmpty()) return BigDecimal.ZERO;
        try { return new BigDecimal(v.replaceAll("[^0-9.]", "")); }
        catch (Exception e) { return BigDecimal.ZERO; }
    }
}
