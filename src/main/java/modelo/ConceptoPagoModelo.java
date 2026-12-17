package modelo;

public class ConceptoPagoModelo {

    private int idConcepto;
    private String codigo;
    private String nombre;
    private String plantillaTexto;
    private boolean activo;
    private int orden;

    public ConceptoPagoModelo() {}

    // GETTERS
    public int getIdConcepto()         { return idConcepto; }
    public String getCodigo()          { return codigo; }
    public String getNombre()          { return nombre; }
    public String getPlantillaTexto()  { return plantillaTexto; }
    public boolean isActivo()          { return activo; }
    public int getOrden()              { return orden; }

    // SETTERS
    public void setIdConcepto(int v)        { this.idConcepto = v; }
    public void setCodigo(String v)         { this.codigo = v; }
    public void setNombre(String v)         { this.nombre = v; }
    public void setPlantillaTexto(String v) { this.plantillaTexto = v; }
    public void setActivo(boolean v)        { this.activo = v; }
    public void setOrden(int v)             { this.orden = v; }
}
