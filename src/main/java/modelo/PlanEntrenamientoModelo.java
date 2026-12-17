package modelo;

import java.sql.Date;

public class PlanEntrenamientoModelo {
    private int idPlanEntrenamiento;
    private int idAlumno;
    private String nombre;
    private String objetivo;
    private String nivel;
    private Date fechaCreacion;
    private Date fechaAsignacion;
    private boolean activo;
    private boolean generadoPorIa;
    private String observaciones;
    // Campos de conveniencia para el JOIN con alumnos (no se persisten)
private String nombreAlumnoJoin;
private String apellidoAlumnoJoin;

public String getNombreAlumnoJoin()  { return nombreAlumnoJoin; }
public String getApellidoAlumnoJoin(){ return apellidoAlumnoJoin; }
public void setNombreAlumnoJoin(String v)   { this.nombreAlumnoJoin = v; }
public void setApellidoAlumnoJoin(String v) { this.apellidoAlumnoJoin = v; }
    
    // Datos adicionales para vistas (no están en la tabla)
    private String nombreAlumno;
    private String apellidoAlumno;
    
    public PlanEntrenamientoModelo() {}
    
    // Constructor básico
    public PlanEntrenamientoModelo(int idAlumno, String nombre) {
        this.idAlumno = idAlumno;
        this.nombre = nombre;
        this.activo = true;
        this.generadoPorIa = false;
    }
    
    // GETTERS
    public int getIdPlanEntrenamiento() { return idPlanEntrenamiento; }
    public int getIdAlumno() { return idAlumno; }
    public String getNombre() { return nombre; }
    public String getObjetivo() { return objetivo; }
    public String getNivel() { return nivel; }
    public Date getFechaCreacion() { return fechaCreacion; }
    public Date getFechaAsignacion() { return fechaAsignacion; }
    public boolean isActivo() { return activo; }
    public boolean isGeneradoPorIa() { return generadoPorIa; }
    public String getObservaciones() { return observaciones; }
    public String getNombreAlumno() { return nombreAlumno; }
    public String getApellidoAlumno() { return apellidoAlumno; }
    
    // SETTERS
    public void setIdPlanEntrenamiento(int idPlanEntrenamiento) { this.idPlanEntrenamiento = idPlanEntrenamiento; }
    public void setIdAlumno(int idAlumno) { this.idAlumno = idAlumno; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public void setObjetivo(String objetivo) { this.objetivo = objetivo; }
    public void setNivel(String nivel) { this.nivel = nivel; }
    public void setFechaCreacion(Date fechaCreacion) { this.fechaCreacion = fechaCreacion; }
    public void setFechaAsignacion(Date fechaAsignacion) { this.fechaAsignacion = fechaAsignacion; }
    public void setActivo(boolean activo) { this.activo = activo; }
    public void setGeneradoPorIa(boolean generadoPorIa) { this.generadoPorIa = generadoPorIa; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones; }
    public void setNombreAlumno(String nombreAlumno) { this.nombreAlumno = nombreAlumno; }
    public void setApellidoAlumno(String apellidoAlumno) { this.apellidoAlumno = apellidoAlumno; }
}