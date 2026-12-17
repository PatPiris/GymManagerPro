package modelo;
import java.math.BigDecimal;
import java.sql.Date;
public class EvaluacionFisicaModelo {
    private int idEvaluacion;
    private int idAlumno;
    private Date fechaEvaluacion;
    private BigDecimal peso;
    private BigDecimal altura;
    private BigDecimal imc;
    private BigDecimal porcentajeGrasa;
    private BigDecimal masaMuscular;
    private String observaciones;
    private String evaluador;

    // Campos de conveniencia para el JOIN con alumnos (no se persisten)
    private String nombreAlumnoJoin;
    private String apellidoAlumnoJoin;

    public EvaluacionFisicaModelo() {
    }
    public int getIdEvaluacion() {
        return idEvaluacion;
    }
    public int getIdAlumno() {
        return idAlumno;
    }
    public Date getFechaEvaluacion() {
        return fechaEvaluacion;
    }
    public BigDecimal getPeso() {
        return peso;
    }
    public BigDecimal getAltura() {
        return altura;
    }
    public BigDecimal getImc() {
        return imc;
    }
    public BigDecimal getPorcentajeGrasa() {
        return porcentajeGrasa;
    }
    public BigDecimal getMasaMuscular() {
        return masaMuscular;
    }
    public String getObservaciones() {
        return observaciones;
    }
    public String getEvaluador() {
        return evaluador;
    }
    public String getNombreAlumnoJoin() {
        return nombreAlumnoJoin;
    }
    public String getApellidoAlumnoJoin() {
        return apellidoAlumnoJoin;
    }
    public void setIdEvaluacion(int v) {
        this.idEvaluacion = v;
    }
    public void setIdAlumno(int v) {
        this.idAlumno = v;
    }
    public void setFechaEvaluacion(Date v) {
        this.fechaEvaluacion = v;
    }
    public void setPeso(BigDecimal v) {
        this.peso = v;
    }
    public void setAltura(BigDecimal v) {
        this.altura = v;
    }
    public void setImc(BigDecimal v) {
        this.imc = v;
    }
    public void setPorcentajeGrasa(BigDecimal v) {
        this.porcentajeGrasa = v;
    }
    public void setMasaMuscular(BigDecimal v) {
        this.masaMuscular = v;
    }
    public void setObservaciones(String v) {
        this.observaciones = v;
    }
    public void setEvaluador(String v) {
        this.evaluador = v;
    }
    public void setNombreAlumnoJoin(String v) {
        this.nombreAlumnoJoin = v;
    }
    public void setApellidoAlumnoJoin(String v) {
        this.apellidoAlumnoJoin = v;
    }
    public BigDecimal calcularIMC() {
        if (peso == null || altura == null || altura.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        // IMC = peso / altura²
        BigDecimal alturaAl2 = altura.multiply(altura);
        return peso.divide(alturaAl2, 2, java.math.RoundingMode.HALF_UP);
    }
}
