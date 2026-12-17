package modelo;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Timestamp;

public class PagoModelo {

    private int idPago;
    private int idAlumno;
    private String descripcion;
    private BigDecimal monto;
    private Date fechaPago;
    private Date fechaVencimiento;
    private String metodoPago;
    private String estado;
    private String numeroFactura;
    private String timbrado;
    private Integer tasaIva;
    private String observaciones;
    private Timestamp fechaCreacion;

    // Datos adicionales para vistas (no están en la tabla)
    private String nombreAlumno;
    private String apellidoAlumno;
    private String documentoAlumno;

    public PagoModelo() {}

    // GETTERS
    public int getIdPago()                 { return idPago; }
    public int getIdAlumno()               { return idAlumno; }
    public String getDescripcion()         { return descripcion; }
    public BigDecimal getMonto()           { return monto; }
    public Date getFechaPago()             { return fechaPago; }
    public Date getFechaVencimiento()      { return fechaVencimiento; }
    public String getMetodoPago()          { return metodoPago; }
    public String getEstado()              { return estado; }
    public String getNumeroFactura()       { return numeroFactura; }
    public String getTimbrado()            { return timbrado; }
    public Integer getTasaIva()            { return tasaIva; }
    public String getObservaciones()       { return observaciones; }
    public Timestamp getFechaCreacion()    { return fechaCreacion; }
    public String getNombreAlumno()        { return nombreAlumno; }
    public String getApellidoAlumno()      { return apellidoAlumno; }
    public String getDocumentoAlumno()     { return documentoAlumno; }

    // SETTERS
    public void setIdPago(int v)               { this.idPago = v; }
    public void setIdAlumno(int v)             { this.idAlumno = v; }
    public void setDescripcion(String v)       { this.descripcion = v; }
    public void setMonto(BigDecimal v)         { this.monto = v; }
    public void setFechaPago(Date v)           { this.fechaPago = v; }
    public void setFechaVencimiento(Date v)    { this.fechaVencimiento = v; }
    public void setMetodoPago(String v)        { this.metodoPago = v; }
    public void setEstado(String v)            { this.estado = v; }
    public void setNumeroFactura(String v)     { this.numeroFactura = v; }
    public void setTimbrado(String v)          { this.timbrado = v; }
    public void setTasaIva(Integer v)          { this.tasaIva = v; }
    public void setObservaciones(String v)     { this.observaciones = v; }
    public void setFechaCreacion(Timestamp v)  { this.fechaCreacion = v; }
    public void setNombreAlumno(String v)      { this.nombreAlumno = v; }
    public void setApellidoAlumno(String v)    { this.apellidoAlumno = v; }
    public void setDocumentoAlumno(String v)   { this.documentoAlumno = v; }
}
