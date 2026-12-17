package util;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Claves de licencia de GymManagerPro.
 *
 * Formato:  GMP-TIPO-AAAAMMDD-FIRMA
 *   TIPO    DEMO (prueba con límites) o FULL (licencia completa)
 *   FECHA   último día de validez (99991231 = sin vencimiento)
 *   FIRMA   12 caracteres hexadecimales: HMAC-SHA256 de "TIPO|FECHA"
 *
 * La clave se valida sin conexión a internet: si alguien cambia el tipo o la
 * fecha, la firma deja de coincidir y la clave se rechaza.
 * Las claves se generan con util.GeneradorLicencia.
 */
public final class Licencia {

    public static final String TIPO_DEMO     = "DEMO";
    public static final String TIPO_COMPLETA = "COMPLETA";
    public static final String TIPO_SIN      = "SIN_LICENCIA";

    /** Límites de la versión de demostración (también rigen cuando no hay licencia). */
    public static final int LIMITE_ALUMNOS_DEMO  = 15;
    public static final int LIMITE_USUARIOS_DEMO = 8;

    public static final LocalDate SIN_VENCIMIENTO = LocalDate.of(9999, 12, 31);

    // Secreto con el que se firman las claves. Si se cambia, hay que volver a generarlas.
    private static final String SECRETO = "GymManagerPro|SNPP-CTA-Paraguay-Corea|2026";
    private static final DateTimeFormatter FECHA = DateTimeFormatter.BASIC_ISO_DATE;

    private Licencia() {}

    /** Datos que contiene una clave válida. */
    public static final class Datos {
        public final String tipo;            // DEMO o COMPLETA
        public final LocalDate vencimiento;  // SIN_VENCIMIENTO si no vence

        Datos(String tipo, LocalDate vencimiento) {
            this.tipo = tipo;
            this.vencimiento = vencimiento;
        }
    }

    /** Genera una clave. tipo: "DEMO" o "COMPLETA". */
    public static String generar(String tipo, LocalDate vencimiento) {
        String t = TIPO_DEMO.equalsIgnoreCase(tipo) ? "DEMO" : "FULL";
        String f = vencimiento.format(FECHA);
        return "GMP-" + t + "-" + f + "-" + firma(t + "|" + f);
    }

    /** Valida una clave; si no es válida lanza IllegalArgumentException con el motivo. */
    public static Datos validar(String clave) {
        if (clave == null) throw new IllegalArgumentException("Ingrese la clave de licencia");
        String[] p = clave.trim().toUpperCase().split("-");
        if (p.length != 4 || !"GMP".equals(p[0])) {
            throw new IllegalArgumentException("El formato de la clave no es válido");
        }
        String t = p[1], f = p[2];
        if (!("DEMO".equals(t) || "FULL".equals(t))) {
            throw new IllegalArgumentException("El tipo de licencia no es válido");
        }
        LocalDate venc;
        try {
            venc = LocalDate.parse(f, FECHA);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("La fecha de la clave no es válida");
        }
        if (!firma(t + "|" + f).equalsIgnoreCase(p[3])) {
            throw new IllegalArgumentException("La clave no es auténtica");
        }
        return new Datos("DEMO".equals(t) ? TIPO_DEMO : TIPO_COMPLETA, venc);
    }

    private static String firma(String texto) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(SECRETO.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] h = mac.doFinal(texto.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 6; i++) sb.append(String.format("%02X", h[i]));
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo calcular la firma de la licencia", e);
        }
    }
}
