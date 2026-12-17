package DAO;

import DAO.Conexion;
import modelo.AlimentoModelo;
import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class AlimentoDAO {
    
    // LISTAR TODOS LOS ALIMENTOS
    public List<AlimentoModelo> listar() {
        List<AlimentoModelo> lista = new ArrayList<>();
        String sql = "SELECT id_alimento, nombre, categoria, calorias, proteinas, carbohidratos, grasas, unidad_medida, activo FROM alimentos ORDER BY nombre";
        
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            
            while (rs.next()) {
                lista.add(mapearAlimento(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return lista;
    }
    
    // LISTAR ALIMENTOS POR CATEGORÍA
    public List<AlimentoModelo> listarPorCategoria(String categoria) {
        List<AlimentoModelo> lista = new ArrayList<>();
        String sql = "SELECT id_alimento, nombre, categoria, calorias, proteinas, carbohidratos, grasas, unidad_medida, activo FROM alimentos WHERE categoria = ? ORDER BY nombre";
        
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            
            ps.setString(1, categoria);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                lista.add(mapearAlimento(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return lista;
    }
    
    // LISTAR SOLO ALIMENTOS ACTIVOS
    public List<AlimentoModelo> listarActivos() {
        List<AlimentoModelo> lista = new ArrayList<>();
        String sql = "SELECT id_alimento, nombre, categoria, calorias, proteinas, carbohidratos, grasas, unidad_medida, activo FROM alimentos WHERE activo = true ORDER BY nombre";
        
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            
            while (rs.next()) {
                lista.add(mapearAlimento(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return lista;
    }
    
    // BUSCAR ALIMENTO POR ID
    public AlimentoModelo findById(int id) {
        String sql = "SELECT id_alimento, nombre, categoria, calorias, proteinas, carbohidratos, grasas, unidad_medida, activo FROM alimentos WHERE id_alimento = ?";
        
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapearAlimento(rs);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }
    
    // BUSCAR ALIMENTO POR NOMBRE
    public AlimentoModelo findByNombre(String nombre) {
        String sql = "SELECT id_alimento, nombre, categoria, calorias, proteinas, carbohidratos, grasas, unidad_medida, activo FROM alimentos WHERE nombre = ?";
        
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            
            ps.setString(1, nombre);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapearAlimento(rs);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }
    
    // GUARDAR NUEVO ALIMENTO
    public boolean guardar(AlimentoModelo a) {
        String sql = "INSERT INTO alimentos (nombre, categoria, calorias, proteinas, carbohidratos, grasas, unidad_medida, activo) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            
            ps.setString(1, a.getNombre());
            ps.setString(2, a.getCategoria());
            ps.setBigDecimal(3, a.getCalorias());
            ps.setBigDecimal(4, a.getProteinas());
            ps.setBigDecimal(5, a.getCarbohidratos());
            ps.setBigDecimal(6, a.getGrasas());
            ps.setString(7, a.getUnidadMedida());
            ps.setBoolean(8, a.isActivo());
            
            int affected = ps.executeUpdate();
            if (affected > 0) {
                ResultSet rs = ps.getGeneratedKeys();
                if (rs.next()) {
                    a.setIdAlimento(rs.getInt(1));
                }
                rs.close();
            }
            return affected > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
    
    // ACTUALIZAR ALIMENTO
    public boolean actualizar(AlimentoModelo a) {
        String sql = "UPDATE alimentos SET nombre=?, categoria=?, calorias=?, proteinas=?, carbohidratos=?, grasas=?, unidad_medida=?, activo=? WHERE id_alimento=?";
        
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            
            ps.setString(1, a.getNombre());
            ps.setString(2, a.getCategoria());
            ps.setBigDecimal(3, a.getCalorias());
            ps.setBigDecimal(4, a.getProteinas());
            ps.setBigDecimal(5, a.getCarbohidratos());
            ps.setBigDecimal(6, a.getGrasas());
            ps.setString(7, a.getUnidadMedida());
            ps.setBoolean(8, a.isActivo());
            ps.setInt(9, a.getIdAlimento());
            
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
    
    // ELIMINAR ALIMENTO
    public boolean eliminar(int id) {
        String sql = "DELETE FROM alimentos WHERE id_alimento = ?";
        
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
    
    // MAPEAR ALIMENTO
    private AlimentoModelo mapearAlimento(ResultSet rs) throws SQLException {
        AlimentoModelo a = new AlimentoModelo();
        a.setIdAlimento(rs.getInt("id_alimento"));
        a.setNombre(rs.getString("nombre"));
        a.setCategoria(rs.getString("categoria"));
        a.setCalorias(rs.getBigDecimal("calorias"));
        a.setProteinas(rs.getBigDecimal("proteinas"));
        a.setCarbohidratos(rs.getBigDecimal("carbohidratos"));
        a.setGrasas(rs.getBigDecimal("grasas"));
        a.setUnidadMedida(rs.getString("unidad_medida"));
        a.setActivo(rs.getBoolean("activo"));
        return a;
    }
}