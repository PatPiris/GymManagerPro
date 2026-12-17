<%@ page contentType="application/pdf" pageEncoding="UTF-8" session="false" %><%@ page import="net.sf.jasperreports.engine.JasperPrint, net.sf.jasperreports.engine.export.JRPdfExporter, net.sf.jasperreports.export.SimpleExporterInput, net.sf.jasperreports.export.SimpleOutputStreamExporterOutput" %><%
    // Página que exporta a PDF el informe de JasperReports preparado por InformeServlet.
    JasperPrint print = (JasperPrint) request.getAttribute("informePrint");
    String nombrePdf = (String) request.getAttribute("informeNombrePdf");
    if (print == null) {
        response.sendError(HttpServletResponse.SC_BAD_REQUEST, "No hay informe para mostrar");
        return;
    }
    response.setHeader("Content-Disposition", "inline; filename=" + nombrePdf);

    JRPdfExporter exporter = new JRPdfExporter();
    exporter.setExporterInput(new SimpleExporterInput(print));
    exporter.setExporterOutput(new SimpleOutputStreamExporterOutput(response.getOutputStream()));
    exporter.exportReport();

    out.clear();
    out = pageContext.pushBody();
%>
