package modelo;

import java.sql.Date;
import java.sql.Timestamp;

public class TimbradoModelo {

    private int idTimbrado;
    private String numeroTimbrado;
    private String puntoExpedicion;
    private Date fechaInicioVigencia;
    private Date fechaFinVigencia;
    private boolean activo;
    private Timestamp fechaCreacion;

    public TimbradoModelo() {}

    // GETTERS
    public int getIdTimbrado()             { return idTimbrado; }
    public String getNumeroTimbrado()      { return numeroTimbrado; }
    public String getPuntoExpedicion()     { return puntoExpedicion; }
    public Date getFechaInicioVigencia()   { return fechaInicioVigencia; }
    public Date getFechaFinVigencia()      { return fechaFinVigencia; }
    public boolean isActivo()              { return activo; }
    public Timestamp getFechaCreacion()    { return fechaCreacion; }

    // SETTERS
    public void setIdTimbrado(int v)               { this.idTimbrado = v; }
    public void setNumeroTimbrado(String v)        { this.numeroTimbrado = v; }
    public void setPuntoExpedicion(String v)       { this.puntoExpedicion = v; }
    public void setFechaInicioVigencia(Date v)     { this.fechaInicioVigencia = v; }
    public void setFechaFinVigencia(Date v)        { this.fechaFinVigencia = v; }
    public void setActivo(boolean v)               { this.activo = v; }
    public void setFechaCreacion(Timestamp v)      { this.fechaCreacion = v; }

    /**
     * Indica si el timbrado ya vencio, comparando su fecha de fin de
     * vigencia contra la fecha actual del sistema.
     */
    public boolean estaVencido() {
        if (fechaFinVigencia == null) return false;
        return fechaFinVigencia.before(new Date(System.currentTimeMillis()));
    }

    /**
     * Dias restantes hasta el vencimiento (negativo si ya vencio).
     */
    public long diasParaVencer() {
        if (fechaFinVigencia == null) return 0;
        long diffMillis = fechaFinVigencia.getTime() - System.currentTimeMillis();
        return diffMillis / (1000 * 60 * 60 * 24);
    }
}
