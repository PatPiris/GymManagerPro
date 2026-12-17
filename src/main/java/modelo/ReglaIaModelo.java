package modelo;

import java.math.BigDecimal;

public class ReglaIaModelo {
    private int idRegla;
    private String nombreRegla;
    private String descripcion;
    private String objetivo;
    private BigDecimal factorCalorias;
    private BigDecimal proteinasPorKg;
    private BigDecimal carbosPorKg;
    private BigDecimal grasasPorKg;
    private boolean diasActiva;
    private int prioridad;
    
    public ReglaIaModelo() {}
    
    // Constructor básico
    public ReglaIaModelo(String nombreRegla) {
        this.nombreRegla = nombreRegla;
        this.diasActiva = true;
    }
    
    // Constructor completo
    public ReglaIaModelo(String nombreRegla, String descripcion, String objetivo,
                         BigDecimal factorCalorias, BigDecimal proteinasPorKg,
                         BigDecimal carbosPorKg, BigDecimal grasasPorKg,
                         boolean diasActiva, int prioridad) {
        this.nombreRegla = nombreRegla;
        this.descripcion = descripcion;
        this.objetivo = objetivo;
        this.factorCalorias = factorCalorias;
        this.proteinasPorKg = proteinasPorKg;
        this.carbosPorKg = carbosPorKg;
        this.grasasPorKg = grasasPorKg;
        this.diasActiva = diasActiva;
        this.prioridad = prioridad;
    }
    
    // GETTERS
    public int getIdRegla() { return idRegla; }
    public String getNombreRegla() { return nombreRegla; }
    public String getDescripcion() { return descripcion; }
    public String getObjetivo() { return objetivo; }
    public BigDecimal getFactorCalorias() { return factorCalorias; }
    public BigDecimal getProteinasPorKg() { return proteinasPorKg; }
    public BigDecimal getCarbosPorKg() { return carbosPorKg; }
    public BigDecimal getGrasasPorKg() { return grasasPorKg; }
    public boolean isDiasActiva() { return diasActiva; }
    public int getPrioridad() { return prioridad; }
    
    // SETTERS
    public void setIdRegla(int idRegla) { this.idRegla = idRegla; }
    public void setNombreRegla(String nombreRegla) { this.nombreRegla = nombreRegla; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public void setObjetivo(String objetivo) { this.objetivo = objetivo; }
    public void setFactorCalorias(BigDecimal factorCalorias) { this.factorCalorias = factorCalorias; }
    public void setProteinasPorKg(BigDecimal proteinasPorKg) { this.proteinasPorKg = proteinasPorKg; }
    public void setCarbosPorKg(BigDecimal carbosPorKg) { this.carbosPorKg = carbosPorKg; }
    public void setGrasasPorKg(BigDecimal grasasPorKg) { this.grasasPorKg = grasasPorKg; }
    public void setDiasActiva(boolean diasActiva) { this.diasActiva = diasActiva; }
    public void setPrioridad(int prioridad) { this.prioridad = prioridad; }
}