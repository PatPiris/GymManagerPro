package DAO;

import DAO.Conexion;
import modelo.EjercicioModelo;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class EjercicioDAO {
    
    // LISTAR TODOS LOS EJERCICIOS
    public List<EjercicioModelo> listar() {
        List<EjercicioModelo> lista = new ArrayList<>();
        String sql = "SELECT id_ejercicio, nombre, grupo_muscular, descripcion, nivel, objetivo_principal, url_video, imagen_referencia, activo FROM ejercicios ORDER BY id_ejercicio";
        
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            
            while (rs.next()) {
                lista.add(mapearEjercicio(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return lista;
    }
    
    // LISTAR EJERCICIOS POR GRUPO MUSCULAR
    public List<EjercicioModelo> listarPorGrupoMuscular(String grupoMuscular) {
        List<EjercicioModelo> lista = new ArrayList<>();
        String sql = "SELECT id_ejercicio, nombre, grupo_muscular, descripcion, nivel, objetivo_principal, url_video, imagen_referencia, activo FROM ejercicios WHERE grupo_muscular = ? ORDER BY nombre";
        
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            
            ps.setString(1, grupoMuscular);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                lista.add(mapearEjercicio(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return lista;
    }
    
    // LISTAR EJERCICIOS POR NIVEL
    public List<EjercicioModelo> listarPorNivel(String nivel) {
        List<EjercicioModelo> lista = new ArrayList<>();
        String sql = "SELECT id_ejercicio, nombre, grupo_muscular, descripcion, nivel, objetivo_principal, url_video, imagen_referencia, activo FROM ejercicios WHERE nivel = ? ORDER BY nombre";
        
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            
            ps.setString(1, nivel);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                lista.add(mapearEjercicio(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return lista;
    }
    
    // LISTAR SOLO EJERCICIOS ACTIVOS
    public List<EjercicioModelo> listarActivos() {
        List<EjercicioModelo> lista = new ArrayList<>();
        String sql = "SELECT id_ejercicio, nombre, grupo_muscular, descripcion, nivel, objetivo_principal, url_video, imagen_referencia, activo FROM ejercicios WHERE activo = true ORDER BY nombre";
        
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            
            while (rs.next()) {
                lista.add(mapearEjercicio(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return lista;
    }
    
    // BUSCAR EJERCICIO POR ID
    public EjercicioModelo findById(int id) {
        String sql = "SELECT id_ejercicio, nombre, grupo_muscular, descripcion, nivel, objetivo_principal, url_video, imagen_referencia, activo FROM ejercicios WHERE id_ejercicio = ?";
        
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapearEjercicio(rs);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }
    
    // BUSCAR EJERCICIO POR NOMBRE
    public EjercicioModelo findByNombre(String nombre) {
        String sql = "SELECT id_ejercicio, nombre, grupo_muscular, descripcion, nivel, objetivo_principal, url_video, imagen_referencia, activo FROM ejercicios WHERE nombre = ?";
        
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            
            ps.setString(1, nombre);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapearEjercicio(rs);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }
    
    // GUARDAR NUEVO EJERCICIO
    public boolean guardar(EjercicioModelo e) {
        String sql = "INSERT INTO ejercicios (nombre, grupo_muscular, descripcion, nivel, objetivo_principal, url_video, imagen_referencia, activo) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            
            ps.setString(1, e.getNombre());
            ps.setString(2, e.getGrupoMuscular());
            ps.setString(3, e.getDescripcion());
            ps.setString(4, e.getNivel());
            ps.setString(5, e.getObjetivoPrincipal());
            ps.setString(6, e.getUrlVideo());
            ps.setString(7, e.getImagenReferencia());
            ps.setBoolean(8, e.isActivo());
            
            int affected = ps.executeUpdate();
            if (affected > 0) {
                ResultSet rs = ps.getGeneratedKeys();
                if (rs.next()) {
                    e.setIdEjercicio(rs.getInt(1));
                }
                rs.close();
            }
            return affected > 0;
        } catch (SQLException ex) {
            ex.printStackTrace();
            return false;
        }
    }
    
    // ACTUALIZAR EJERCICIO
    public boolean actualizar(EjercicioModelo e) {
        String sql = "UPDATE ejercicios SET nombre=?, grupo_muscular=?, descripcion=?, nivel=?, objetivo_principal=?, url_video=?, imagen_referencia=?, activo=? WHERE id_ejercicio=?";
        
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            
            ps.setString(1, e.getNombre());
            ps.setString(2, e.getGrupoMuscular());
            ps.setString(3, e.getDescripcion());
            ps.setString(4, e.getNivel());
            ps.setString(5, e.getObjetivoPrincipal());
            ps.setString(6, e.getUrlVideo());
            ps.setString(7, e.getImagenReferencia());
            ps.setBoolean(8, e.isActivo());
            ps.setInt(9, e.getIdEjercicio());
            
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            ex.printStackTrace();
            return false;
        }
    }
    
    // ELIMINAR EJERCICIO
    public boolean eliminar(int id) {
        String sql = "DELETE FROM ejercicios WHERE id_ejercicio = ?";
        
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            ex.printStackTrace();
            return false;
        }
    }
    
    // MAPEAR EJERCICIO
    private EjercicioModelo mapearEjercicio(ResultSet rs) throws SQLException {
        EjercicioModelo e = new EjercicioModelo();
        e.setIdEjercicio(rs.getInt("id_ejercicio"));
        e.setNombre(rs.getString("nombre"));
        e.setGrupoMuscular(rs.getString("grupo_muscular"));
        e.setDescripcion(rs.getString("descripcion"));
        e.setNivel(rs.getString("nivel"));
        e.setObjetivoPrincipal(rs.getString("objetivo_principal"));
        e.setUrlVideo(rs.getString("url_video"));
        e.setImagenReferencia(rs.getString("imagen_referencia"));
        e.setActivo(rs.getBoolean("activo"));
        return e;
    }
}