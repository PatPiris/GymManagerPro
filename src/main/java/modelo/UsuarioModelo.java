package modelo;

import java.sql.Timestamp;

public class UsuarioModelo {
    private int idUsuario;
    private String username;
    private String password;
    private String nombre;
    private String apellido;
    private String email;
    private String telefono;
    private String rol;
    private boolean activo;
    private Timestamp fechaCreacion;
    private Timestamp ultimoAcceso;
    
    // Nombre completo (para vistas)
    private String nombreCompleto;
    
    public UsuarioModelo() {}
    
    // Constructor básico
    public UsuarioModelo(String username, String password, String nombre, String apellido, String email, String rol) {
        this.username = username;
        this.password = password;
        this.nombre = nombre;
        this.apellido = apellido;
        this.email = email;
        this.rol = rol;
        this.activo = true;
    }
    
    // GETTERS
    public int getIdUsuario() { return idUsuario; }
    public String getUsername() { return username; }
    public String getPassword() { return password; }
    public String getNombre() { return nombre; }
    public String getApellido() { return apellido; }
    public String getEmail() { return email; }
    public String getTelefono() { return telefono; }
    public String getRol() { return rol; }
    public boolean isActivo() { return activo; }
    public Timestamp getFechaCreacion() { return fechaCreacion; }
    public Timestamp getUltimoAcceso() { return ultimoAcceso; }
    public String getNombreCompleto() { 
        return (nombre != null ? nombre : "") + " " + (apellido != null ? apellido : "");
    }
    
    // SETTERS
    public void setIdUsuario(int idUsuario) { this.idUsuario = idUsuario; }
    public void setUsername(String username) { this.username = username; }
    public void setPassword(String password) { this.password = password; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public void setApellido(String apellido) { this.apellido = apellido; }
    public void setEmail(String email) { this.email = email; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public void setRol(String rol) { this.rol = rol; }
    public void setActivo(boolean activo) { this.activo = activo; }
    public void setFechaCreacion(Timestamp fechaCreacion) { this.fechaCreacion = fechaCreacion; }
    public void setUltimoAcceso(Timestamp ultimoAcceso) { this.ultimoAcceso = ultimoAcceso; }
    public void setNombreCompleto(String nombreCompleto) { this.nombreCompleto = nombreCompleto; }
}