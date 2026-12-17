package modelo;

public class EjercicioModelo {
    private int idEjercicio;
    private String nombre;
    private String grupoMuscular;
    private String descripcion;
    private String nivel;
    private String objetivoPrincipal;
    private String urlVideo;
    private String imagenReferencia;
    private boolean activo;
    
    public EjercicioModelo() {}
    
    // Constructor básico
    public EjercicioModelo(String nombre, String grupoMuscular) {
        this.nombre = nombre;
        this.grupoMuscular = grupoMuscular;
        this.activo = true;
    }
    
    // Constructor completo
    public EjercicioModelo(String nombre, String grupoMuscular, String descripcion, String nivel, String objetivoPrincipal, boolean activo) {
        this.nombre = nombre;
        this.grupoMuscular = grupoMuscular;
        this.descripcion = descripcion;
        this.nivel = nivel;
        this.objetivoPrincipal = objetivoPrincipal;
        this.activo = activo;
    }
    
    // GETTERS
    public int getIdEjercicio() { return idEjercicio; }
    public String getNombre() { return nombre; }
    public String getGrupoMuscular() { return grupoMuscular; }
    public String getDescripcion() { return descripcion; }
    public String getNivel() { return nivel; }
    public String getObjetivoPrincipal() { return objetivoPrincipal; }
    public String getUrlVideo() { return urlVideo; }
    public String getImagenReferencia() { return imagenReferencia; }
    public boolean isActivo() { return activo; }
    
    // SETTERS
    public void setIdEjercicio(int idEjercicio) { this.idEjercicio = idEjercicio; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public void setGrupoMuscular(String grupoMuscular) { this.grupoMuscular = grupoMuscular; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public void setNivel(String nivel) { this.nivel = nivel; }
    public void setObjetivoPrincipal(String objetivoPrincipal) { this.objetivoPrincipal = objetivoPrincipal; }
    public void setUrlVideo(String urlVideo) { this.urlVideo = urlVideo; }
    public void setImagenReferencia(String imagenReferencia) { this.imagenReferencia = imagenReferencia; }
    public void setActivo(boolean activo) { this.activo = activo; }
}