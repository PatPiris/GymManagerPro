package DAO;

import DAO.Conexion;
import modelo.ReglaIaModelo;
import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ReglaIaDAO {
    
    // LISTAR TODAS LAS REGLAS IA
    public List<ReglaIaModelo> listar() {
        List<ReglaIaModelo> lista = new ArrayList<>();
        String sql = "SELECT id_regla, nombre_regla, descripcion, objetivo, factor_calorias, " +
                     "proteinas_por_kg, carbos_por_kg, grasas_por_kg, dias_activa, prioridad " +
                     "FROM reglas_ia ORDER BY prioridad";
        
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            
            while (rs.next()) {
                lista.add(mapearRegla(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return lista;
    }
    
    // LISTAR REGLAS POR OBJETIVO
    public List<ReglaIaModelo> listarPorObjetivo(String objetivo) {
        List<ReglaIaModelo> lista = new ArrayList<>();
        String sql = "SELECT id_regla, nombre_regla, descripcion, objetivo, factor_calorias, " +
                     "proteinas_por_kg, carbos_por_kg, grasas_por_kg, dias_activa, prioridad " +
                     "FROM reglas_ia WHERE objetivo = ?::objetivo_tipo ORDER BY prioridad";
        
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            
            ps.setString(1, objetivo);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                lista.add(mapearRegla(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return lista;
    }
    
    // LISTAR REGLAS ACTIVAS
    public List<ReglaIaModelo> listarActivas() {
        List<ReglaIaModelo> lista = new ArrayList<>();
        String sql = "SELECT id_regla, nombre_regla, descripcion, objetivo, factor_calorias, " +
                     "proteinas_por_kg, carbos_por_kg, grasas_por_kg, dias_activa, prioridad " +
                     "FROM reglas_ia WHERE dias_activa = true ORDER BY prioridad";
        
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            
            while (rs.next()) {
                lista.add(mapearRegla(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return lista;
    }
    
    // BUSCAR REGLA POR ID
    public ReglaIaModelo findById(int id) {
        String sql = "SELECT id_regla, nombre_regla, descripcion, objetivo, factor_calorias, " +
                     "proteinas_por_kg, carbos_por_kg, grasas_por_kg, dias_activa, prioridad " +
                     "FROM reglas_ia WHERE id_regla = ?";
        
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapearRegla(rs);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }
    
    // BUSCAR REGLA POR NOMBRE
    public ReglaIaModelo findByNombre(String nombre) {
        String sql = "SELECT id_regla, nombre_regla, descripcion, objetivo, factor_calorias, " +
                     "proteinas_por_kg, carbos_por_kg, grasas_por_kg, dias_activa, prioridad " +
                     "FROM reglas_ia WHERE nombre_regla = ?";
        
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            
            ps.setString(1, nombre);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapearRegla(rs);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }
    
    // GUARDAR NUEVA REGLA
    public boolean guardar(ReglaIaModelo r) {
        String sql = "INSERT INTO reglas_ia (nombre_regla, descripcion, objetivo, factor_calorias, " +
                     "proteinas_por_kg, carbos_por_kg, grasas_por_kg, dias_activa, prioridad) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            
            ps.setString(1, r.getNombreRegla());
            ps.setString(2, r.getDescripcion());
            ps.setString(3, r.getObjetivo());
            ps.setBigDecimal(4, r.getFactorCalorias());
            ps.setBigDecimal(5, r.getProteinasPorKg());
            ps.setBigDecimal(6, r.getCarbosPorKg());
            ps.setBigDecimal(7, r.getGrasasPorKg());
            ps.setBoolean(8, r.isDiasActiva());
            ps.setInt(9, r.getPrioridad());
            
            int affected = ps.executeUpdate();
            if (affected > 0) {
                ResultSet rs = ps.getGeneratedKeys();
                if (rs.next()) {
                    r.setIdRegla(rs.getInt(1));
                }
                rs.close();
            }
            return affected > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
    
    // ACTUALIZAR REGLA
    public boolean actualizar(ReglaIaModelo r) {
        String sql = "UPDATE reglas_ia SET nombre_regla=?, descripcion=?, objetivo=?, factor_calorias=?, " +
                     "proteinas_por_kg=?, carbos_por_kg=?, grasas_por_kg=?, dias_activa=?, prioridad=? " +
                     "WHERE id_regla=?";
        
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            
            ps.setString(1, r.getNombreRegla());
            ps.setString(2, r.getDescripcion());
            ps.setString(3, r.getObjetivo());
            ps.setBigDecimal(4, r.getFactorCalorias());
            ps.setBigDecimal(5, r.getProteinasPorKg());
            ps.setBigDecimal(6, r.getCarbosPorKg());
            ps.setBigDecimal(7, r.getGrasasPorKg());
            ps.setBoolean(8, r.isDiasActiva());
            ps.setInt(9, r.getPrioridad());
            ps.setInt(10, r.getIdRegla());
            
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
    
    // ELIMINAR REGLA
    public boolean eliminar(int id) {
        String sql = "DELETE FROM reglas_ia WHERE id_regla = ?";
        
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
    
    // MAPEAR REGLA
    private ReglaIaModelo mapearRegla(ResultSet rs) throws SQLException {
        ReglaIaModelo r = new ReglaIaModelo();
        r.setIdRegla(rs.getInt("id_regla"));
        r.setNombreRegla(rs.getString("nombre_regla"));
        r.setDescripcion(rs.getString("descripcion"));
        r.setObjetivo(rs.getString("objetivo"));
        r.setFactorCalorias(rs.getBigDecimal("factor_calorias"));
        r.setProteinasPorKg(rs.getBigDecimal("proteinas_por_kg"));
        r.setCarbosPorKg(rs.getBigDecimal("carbos_por_kg"));
        r.setGrasasPorKg(rs.getBigDecimal("grasas_por_kg"));
        r.setDiasActiva(rs.getBoolean("dias_activa"));
        r.setPrioridad(rs.getInt("prioridad"));
        return r;
    }
}