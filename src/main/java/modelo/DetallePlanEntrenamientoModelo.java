package modelo;

import java.math.BigDecimal;

public class DetallePlanEntrenamientoModelo {

    private int        idDetalle;
    private int        idPlanEntrenamiento;
    private int        idEjercicio;
    private int        diaSemana;
    private int        series;
    private int        repeticiones;
    private BigDecimal pesoSugerido;
    private int        descansoSegundos;
    private int        ordenEjecucion;

    public DetallePlanEntrenamientoModelo() {}

    public int        getIdDetalle()             { return idDetalle; }
    public int        getIdPlanEntrenamiento()   { return idPlanEntrenamiento; }
    public int        getIdEjercicio()           { return idEjercicio; }
    public int        getDiaSemana()             { return diaSemana; }
    public int        getSeries()                { return series; }
    public int        getRepeticiones()          { return repeticiones; }
    public BigDecimal getPesoSugerido()          { return pesoSugerido; }
    public int        getDescansoSegundos()      { return descansoSegundos; }
    public int        getOrdenEjecucion()        { return ordenEjecucion; }

    public void setIdDetalle(int v)             { this.idDetalle = v; }
    public void setIdPlanEntrenamiento(int v)   { this.idPlanEntrenamiento = v; }
    public void setIdEjercicio(int v)           { this.idEjercicio = v; }
    public void setDiaSemana(int v)             { this.diaSemana = v; }
    public void setSeries(int v)                { this.series = v; }
    public void setRepeticiones(int v)          { this.repeticiones = v; }
    public void setPesoSugerido(BigDecimal v)   { this.pesoSugerido = v; }
    public void setDescansoSegundos(int v)      { this.descansoSegundos = v; }
    public void setOrdenEjecucion(int v)        { this.ordenEjecucion = v; }
}
