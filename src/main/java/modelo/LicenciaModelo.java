package modelo;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import util.Licencia;

/** Licencia activada en el sistema (tabla licencia, una sola fila). */
public class LicenciaModelo {

    private String tipo = Licencia.TIPO_SIN;   // DEMO, COMPLETA o SIN_LICENCIA
    private String clave;
    private String titular;
    private LocalDate vencimiento;              // null = sin licencia
    private Timestamp fechaActivacion;

    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }
    public String getClave() { return clave; }
    public void setClave(String clave) { this.clave = clave; }
    public String getTitular() { return titular; }
    public void setTitular(String titular) { this.titular = titular; }
    public LocalDate getVencimiento() { return vencimiento; }
    public void setVencimiento(LocalDate vencimiento) { this.vencimiento = vencimiento; }
    public Timestamp getFechaActivacion() { return fechaActivacion; }
    public void setFechaActivacion(Timestamp fechaActivacion) { this.fechaActivacion = fechaActivacion; }

    public boolean tieneLicencia() { return !Licencia.TIPO_SIN.equals(tipo); }

    public boolean sinVencimiento() {
        return vencimiento != null && !vencimiento.isBefore(Licencia.SIN_VENCIMIENTO);
    }

    public boolean isVencida() {
        return vencimiento != null && !sinVencimiento() && LocalDate.now().isAfter(vencimiento);
    }

    /** Días que quedan (null si no vence o no hay licencia). */
    public Long diasRestantes() {
        if (vencimiento == null || sinVencimiento()) return null;
        return ChronoUnit.DAYS.between(LocalDate.now(), vencimiento);
    }

    /** Con la licencia vencida el sistema queda en modo consulta (no permite modificar datos). */
    public boolean bloqueaEscritura() { return isVencida(); }

    /** Máximo de alumnos activos; -1 = sin límite. */
    public int limiteAlumnos() {
        return Licencia.TIPO_COMPLETA.equals(tipo) ? -1 : Licencia.LIMITE_ALUMNOS_DEMO;
    }

    /** Máximo de usuarios del personal; -1 = sin límite. */
    public int limiteUsuarios() {
        return Licencia.TIPO_COMPLETA.equals(tipo) ? -1 : Licencia.LIMITE_USUARIOS_DEMO;
    }
}
