package util;

import org.mindrot.jbcrypt.BCrypt;

/**
 * Manejo de contraseñas con BCrypt (RNF-011).
 *
 * - hashear(): genera el hash BCrypt (60 caracteres, empieza con $2a$) para guardar en la base.
 * - verificar(): compara lo que escribió el usuario contra lo guardado.
 *
 * Transicion: si en la base todavia hay una contraseña en texto plano (usuario creado antes
 * del cambio), verificar() la acepta y requiereActualizacion() devuelve true para que quien
 * llama la reemplace por su hash en ese momento.
 */
public final class Contrasenas {

    private static final int COSTO = 10;

    private Contrasenas() {}

    /** Hash BCrypt de la contraseña. */
    public static String hashear(String contrasena) {
        return BCrypt.hashpw(contrasena, BCrypt.gensalt(COSTO));
    }

    /** true si el valor guardado ya es un hash BCrypt. */
    public static boolean esHash(String guardado) {
        return guardado != null && guardado.length() == 60
                && (guardado.startsWith("$2a$") || guardado.startsWith("$2b$") || guardado.startsWith("$2y$"));
    }

    /** Compara la contraseña ingresada con la guardada (hash o, en transicion, texto plano). */
    public static boolean verificar(String ingresada, String guardado) {
        if (ingresada == null || guardado == null) return false;
        if (esHash(guardado)) {
            try {
                return BCrypt.checkpw(ingresada, guardado);
            } catch (IllegalArgumentException e) {
                return false;   // hash mal formado
            }
        }
        return guardado.equals(ingresada);   // contraseña antigua en texto plano
    }

    /** true si lo guardado sigue en texto plano y conviene reemplazarlo por su hash. */
    public static boolean requiereActualizacion(String guardado) {
        return guardado != null && !esHash(guardado);
    }
}
