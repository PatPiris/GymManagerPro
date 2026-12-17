package modelo;

public class PlanSemanalModelo {

    private String dia;
    private String tipoDia;  // estricto, flexible, libre
    private String desayuno;
    private String mediaManana;
    private String almuerzo;
    private String merienda;
    private String cena;

    public PlanSemanalModelo() {}

    public String getDia()         { return dia; }
    public String getTipoDia()     { return tipoDia; }
    public String getDesayuno()    { return desayuno; }
    public String getMediaManana() { return mediaManana; }
    public String getAlmuerzo()    { return almuerzo; }
    public String getMerienda()    { return merienda; }
    public String getCena()        { return cena; }

    public void setDia(String v)         { this.dia = v; }
    public void setTipoDia(String v)     { this.tipoDia = v; }
    public void setDesayuno(String v)    { this.desayuno = v; }
    public void setMediaManana(String v) { this.mediaManana = v; }
    public void setAlmuerzo(String v)    { this.almuerzo = v; }
    public void setMerienda(String v)    { this.merienda = v; }
    public void setCena(String v)        { this.cena = v; }
}
