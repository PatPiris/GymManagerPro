package util;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Utilidad para generar el token único de acceso QR de un alumno y
 * renderizar ese token como imagen PNG.
 *
 * El QR NUNCA contiene el id_alumno en texto plano: contiene un token
 * aleatorio (UUID) que luego se resuelve contra la columna
 * alumnos.qr_token en la base de datos (ver AlumnoDAO.findByQrToken()).
 */
public class GeneradorQR {

    private static final Logger LOG = Logger.getLogger(GeneradorQR.class.getName());

    private static final int TAMANIO_PX = 300;

    /**
     * Genera un token único (UUID sin guiones, 32 caracteres) para
     * identificar al alumno en el QR, sin exponer su ID real.
     */
    public static String generarToken() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    /**
     * Genera la imagen PNG del QR a partir de un token ya existente y
     * la devuelve como arreglo de bytes, lista para escribir en el
     * response o guardar en disco.
     *
     * @param token contenido a codificar (el qr_token del alumno)
     * @return bytes de la imagen PNG
     * @throws GeneradorQRException si ZXing no puede generar el código
     */
    public static byte[] generarPNG(String token) throws GeneradorQRException {
        if (token == null || token.trim().isEmpty()) {
            throw new GeneradorQRException("El token no puede estar vacío");
        }

        try {
            Map<com.google.zxing.EncodeHintType, Object> hints = new HashMap<>();
            hints.put(com.google.zxing.EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
            hints.put(com.google.zxing.EncodeHintType.MARGIN, 1);

            QRCodeWriter writer = new QRCodeWriter();
            BitMatrix matrix = writer.encode(token, BarcodeFormat.QR_CODE, TAMANIO_PX, TAMANIO_PX, hints);

            try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
                MatrixToImageWriter.writeToStream(matrix, "PNG", baos);
                return baos.toByteArray();
            }

        } catch (com.google.zxing.WriterException | IOException e) {
            LOG.log(Level.SEVERE, "Error generando QR para token: " + token, e);
            throw new GeneradorQRException("No se pudo generar el código QR", e);
        }
    }

    /**
     * Excepción específica para errores de generación de QR, para poder
     * distinguirlos de otros errores en el servlet (igual patrón que
     * MotorIA.MotorIAException).
     */
    public static class GeneradorQRException extends Exception {
        public GeneradorQRException(String mensaje) { super(mensaje); }
        public GeneradorQRException(String mensaje, Throwable causa) { super(mensaje, causa); }
    }
}
