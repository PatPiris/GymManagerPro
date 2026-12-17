package modelo;

import java.math.BigDecimal;

public class DetallePlanNutricionalModelo {

    private int        idDetalle;
    private int        idPlanNutricional;
    private Integer    idAlimento;      // nullable — IA no genera IDs de alimentos
    private String     comida;          // DESAYUNO, MEDIA_MANANA, ALMUERZO, MERIENDA, CENA
    private BigDecimal cantidad;
    private BigDecimal caloriasParcial;
    private int        ordenComida;
    private String     descripcion;
    private Integer    diaSemana;       // 1=Lunes ... 7=Domingo
    private String     tipoDia;         // estricto, flexible, libre

    public DetallePlanNutricionalModelo() {}

    public int        getIdDetalle()          { return idDetalle; }
    public int        getIdPlanNutricional()  { return idPlanNutricional; }
    public Integer    getIdAlimento()         { return idAlimento; }
    public String     getComida()             { return comida; }
    public BigDecimal getCantidad()           { return cantidad; }
    public BigDecimal getCaloriasParcial()    { return caloriasParcial; }
    public int        getOrdenComida()        { return ordenComida; }
    public String     getDescripcion()        { return descripcion; }
    public Integer    getDiaSemana()          { return diaSemana; }
    public String     getTipoDia()            { return tipoDia; }

    public void setIdDetalle(int v)             { this.idDetalle = v; }
    public void setIdPlanNutricional(int v)     { this.idPlanNutricional = v; }
    public void setIdAlimento(Integer v)        { this.idAlimento = v; }
    public void setComida(String v)             { this.comida = v; }
    public void setCantidad(BigDecimal v)       { this.cantidad = v; }
    public void setCaloriasParcial(BigDecimal v){ this.caloriasParcial = v; }
    public void setOrdenComida(int v)           { this.ordenComida = v; }
    public void setDescripcion(String v)        { this.descripcion = v; }
    public void setDiaSemana(Integer v)         { this.diaSemana = v; }
    public void setTipoDia(String v)            { this.tipoDia = v; }
}
