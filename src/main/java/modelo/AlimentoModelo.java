package modelo;

import java.math.BigDecimal;

public class AlimentoModelo {
    private int idAlimento;
    private String nombre;
    private String categoria;
    private BigDecimal calorias;
    private BigDecimal proteinas;
    private BigDecimal carbohidratos;
    private BigDecimal grasas;
    private String unidadMedida;
    private boolean activo;
    
    public AlimentoModelo() {}
    
    // Constructor básico
    public AlimentoModelo(String nombre, String categoria, BigDecimal calorias, 
                          BigDecimal proteinas, BigDecimal carbohidratos, 
                          BigDecimal grasas) {
        this.nombre = nombre;
        this.categoria = categoria;
        this.calorias = calorias;
        this.proteinas = proteinas;
        this.carbohidratos = carbohidratos;
        this.grasas = grasas;
        this.activo = true;
    }
    
    // Constructor completo
    public AlimentoModelo(String nombre, String categoria, BigDecimal calorias, 
                          BigDecimal proteinas, BigDecimal carbohidratos, 
                          BigDecimal grasas, String unidadMedida, boolean activo) {
        this.nombre = nombre;
        this.categoria = categoria;
        this.calorias = calorias;
        this.proteinas = proteinas;
        this.carbohidratos = carbohidratos;
        this.grasas = grasas;
        this.unidadMedida = unidadMedida;
        this.activo = activo;
    }
    
    // GETTERS
    public int getIdAlimento() { return idAlimento; }
    public String getNombre() { return nombre; }
    public String getCategoria() { return categoria; }
    public BigDecimal getCalorias() { return calorias; }
    public BigDecimal getProteinas() { return proteinas; }
    public BigDecimal getCarbohidratos() { return carbohidratos; }
    public BigDecimal getGrasas() { return grasas; }
    public String getUnidadMedida() { return unidadMedida; }
    public boolean isActivo() { return activo; }
    
    // SETTERS
    public void setIdAlimento(int idAlimento) { this.idAlimento = idAlimento; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public void setCategoria(String categoria) { this.categoria = categoria; }
    public void setCalorias(BigDecimal calorias) { this.calorias = calorias; }
    public void setProteinas(BigDecimal proteinas) { this.proteinas = proteinas; }
    public void setCarbohidratos(BigDecimal carbohidratos) { this.carbohidratos = carbohidratos; }
    public void setGrasas(BigDecimal grasas) { this.grasas = grasas; }
    public void setUnidadMedida(String unidadMedida) { this.unidadMedida = unidadMedida; }
    public void setActivo(boolean activo) { this.activo = activo; }
}