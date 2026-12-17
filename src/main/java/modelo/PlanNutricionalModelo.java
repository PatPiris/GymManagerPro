package modelo;

import java.math.BigDecimal;
import java.sql.Date;

public class PlanNutricionalModelo {

    private int        idPlanNutricional;
    private int        idAlumno;
    private String     nombre;
    private String     objetivo;
    private BigDecimal caloriasDiarias;
    private BigDecimal proteinasDiarias;
    private BigDecimal carbosDiarios;
    private BigDecimal grasasDiarias;
    private Date       fechaCreacion;
    private Date       fechaAsignacion;
    private boolean    activo;
    private boolean    generadoPorIa;
    private String     observaciones;

    public PlanNutricionalModelo() {}

    public int        getIdPlanNutricional()  { return idPlanNutricional; }
    public int        getIdAlumno()           { return idAlumno; }
    public String     getNombre()             { return nombre; }
    public String     getObjetivo()           { return objetivo; }
    public BigDecimal getCaloriasDiarias()    { return caloriasDiarias; }
    public BigDecimal getProteinasDiarias()   { return proteinasDiarias; }
    public BigDecimal getCarbosDiarios()      { return carbosDiarios; }
    public BigDecimal getGrasasDiarias()      { return grasasDiarias; }
    public Date       getFechaCreacion()      { return fechaCreacion; }
    public Date       getFechaAsignacion()    { return fechaAsignacion; }
    public boolean    isActivo()              { return activo; }
    public boolean    isGeneradoPorIa()       { return generadoPorIa; }
    public String     getObservaciones()      { return observaciones; }

    public void setIdPlanNutricional(int v)      { this.idPlanNutricional = v; }
    public void setIdAlumno(int v)               { this.idAlumno = v; }
    public void setNombre(String v)              { this.nombre = v; }
    public void setObjetivo(String v)            { this.objetivo = v; }
    public void setCaloriasDiarias(BigDecimal v) { this.caloriasDiarias = v; }
    public void setProteinasDiarias(BigDecimal v){ this.proteinasDiarias = v; }
    public void setCarbosDiarios(BigDecimal v)   { this.carbosDiarios = v; }
    public void setGrasasDiarias(BigDecimal v)   { this.grasasDiarias = v; }
    public void setFechaCreacion(Date v)         { this.fechaCreacion = v; }
    public void setFechaAsignacion(Date v)       { this.fechaAsignacion = v; }
    public void setActivo(boolean v)             { this.activo = v; }
    public void setGeneradoPorIa(boolean v)      { this.generadoPorIa = v; }
    public void setObservaciones(String v)       { this.observaciones = v; }
}
