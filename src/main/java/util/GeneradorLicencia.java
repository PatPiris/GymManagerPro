package util;

import java.time.LocalDate;

/**
 * Herramienta para generar claves de licencia. Se ejecuta desde NetBeans
 * (clic derecho > Run File) y muestra las claves en la consola.
 *
 * Uso con argumentos:  TIPO AAAA-MM-DD
 *   Ejemplo:  DEMO 2026-12-31
 *             COMPLETA 9999-12-31
 * Sin argumentos genera tres claves de ejemplo.
 */
public class GeneradorLicencia {

    public static void main(String[] args) {
        if (args.length == 2) {
            System.out.println(Licencia.generar(args[0], LocalDate.parse(args[1])));
            return;
        }
        LocalDate hoy = LocalDate.now();
        System.out.println("DEMO, vence en 30 días (" + hoy.plusDays(30) + "):");
        System.out.println("  " + Licencia.generar("DEMO", hoy.plusDays(30)));
        System.out.println("DEMO ya vencida (para probar el bloqueo):");
        System.out.println("  " + Licencia.generar("DEMO", hoy.minusDays(1)));
        System.out.println("COMPLETA, sin vencimiento:");
        System.out.println("  " + Licencia.generar("COMPLETA", Licencia.SIN_VENCIMIENTO));
    }
}
