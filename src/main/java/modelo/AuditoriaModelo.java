package modelo;

import java.sql.Timestamp;

public class AuditoriaModelo {
    private int idAuditoria;
    private Integer idUsuario;
    private String tablaAfectada;
    private String accion;
    private Integer idRegistro;
    private Timestamp fecha;
    private String detalle;
    
    // Datos adicionales para vistas (no están en la tabla)
    private String nombreUsuario;
    
    public AuditoriaModelo() {}
    
    // Constructor para registrar acciones
    public AuditoriaModelo(Integer idUsuario, String tablaAfectada, String accion, 
                           Integer idRegistro, String detalle) {
        this.idUsuario = idUsuario;
        this.tablaAfectada = tablaAfectada;
        this.accion = accion;
        this.idRegistro = idRegistro;
        this.detalle = detalle;
        this.fecha = new Timestamp(System.currentTimeMillis());
    }
    
    // GETTERS
    public int getIdAuditoria() { return idAuditoria; }
    public Integer getIdUsuario() { return idUsuario; }
    public String getTablaAfectada() { return tablaAfectada; }
    public String getAccion() { return accion; }
    public Integer getIdRegistro() { return idRegistro; }
    public Timestamp getFecha() { return fecha; }
    public String getDetalle() { return detalle; }
    public String getNombreUsuario() { return nombreUsuario; }
    
    // SETTERS
    public void setIdAuditoria(int idAuditoria) { this.idAuditoria = idAuditoria; }
    public void setIdUsuario(Integer idUsuario) { this.idUsuario = idUsuario; }
    public void setTablaAfectada(String tablaAfectada) { this.tablaAfectada = tablaAfectada; }
    public void setAccion(String accion) { this.accion = accion; }
    public void setIdRegistro(Integer idRegistro) { this.idRegistro = idRegistro; }
    public void setFecha(Timestamp fecha) { this.fecha = fecha; }
    public void setDetalle(String detalle) { this.detalle = detalle; }
    public void setNombreUsuario(String nombreUsuario) { this.nombreUsuario = nombreUsuario; }
}