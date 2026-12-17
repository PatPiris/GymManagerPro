package controller;

import DAO.AlumnoDAO;
import util.GeneradorQR;

import javax.servlet.ServletOutputStream;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Sirve la imagen PNG del código QR de un alumno, generándola al vuelo
 * a partir del token guardado en la base (no se guarda la imagen en
 * disco, se regenera en cada request — es liviano para ZXing).
 *
 * Uso: <img src="QRServlet?id_alumno=123">
 */
@WebServlet("/QRServlet")
public class QRServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(QRServlet.class.getName());
    private final AlumnoDAO alumnoDAO = new AlumnoDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        String idParam = request.getParameter("id_alumno");
        if (idParam == null) idParam = request.getParameter("id");

        int idAlumno;
        try {
            idAlumno = Integer.parseInt(idParam);
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "id_alumno inválido");
            return;
        }

        String token = alumnoDAO.obtenerQrToken(idAlumno);
        if (token == null || token.trim().isEmpty()) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "El alumno no tiene un QR generado");
            return;
        }

        try {
            byte[] png = GeneradorQR.generarPNG(token);

            response.setContentType("image/png");
            response.setContentLength(png.length);
            // Evita que el navegador cachee un QR viejo si se regenera
            response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");

            try (ServletOutputStream sos = response.getOutputStream()) {
                sos.write(png);
                sos.flush();
            }

        } catch (GeneradorQR.GeneradorQRException e) {
            LOG.log(Level.SEVERE, "Error generando imagen QR para alumno ID: " + idAlumno, e);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "No se pudo generar el QR");
        }
    }
}
