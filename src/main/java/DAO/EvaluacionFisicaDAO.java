package DAO;

import modelo.EvaluacionFisicaModelo;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class EvaluacionFisicaDAO {

    private static final Logger LOG = Logger.getLogger(EvaluacionFisicaDAO.class.getName());

    /**
     * Lista todas las evaluaciones con el nombre del alumno vía JOIN en una
     * sola consulta, evitando el problema N+1 (un findById por cada fila).
     */
    public List<EvaluacionFisicaModelo> listar() {
        List<EvaluacionFisicaModelo> lista = new ArrayList<>();
        String sql = "SELECT e.*, a.nombre AS nombre_alumno_join, a.apellido AS apellido_alumno_join "
                   + "FROM evaluaciones_fisicas e JOIN alumnos a ON a.id_alumno = e.id_alumno "
                   + "ORDER BY e.fecha_evaluacion DESC";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                EvaluacionFisicaModelo e = mapear(rs);
                e.setNombreAlumnoJoin(rs.getString("nombre_alumno_join"));
                e.setApellidoAlumnoJoin(rs.getString("apellido_alumno_join"));
                lista.add(e);
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error listando evaluaciones", e);
        }
        return lista;
    }

    public List<EvaluacionFisicaModelo> listarPorAlumno(int idAlumno) {
        List<EvaluacionFisicaModelo> lista = new ArrayList<>();
        String sql = "SELECT * FROM evaluaciones_fisicas WHERE id_alumno = ? ORDER BY fecha_evaluacion DESC";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idAlumno);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error listando evaluaciones alumno ID: " + idAlumno, e);
        }
        return lista;
    }

    public EvaluacionFisicaModelo findById(int id) {
        String sql = "SELECT * FROM evaluaciones_fisicas WHERE id_evaluacion = ?";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error buscando evaluación ID: " + id, e);
        }
        return null;
    }

    public EvaluacionFisicaModelo findUltimaPorAlumno(int idAlumno) {
        String sql = "SELECT * FROM evaluaciones_fisicas WHERE id_alumno = ? ORDER BY fecha_evaluacion DESC LIMIT 1";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idAlumno);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error buscando última evaluación alumno ID: " + idAlumno, e);
        }
        return null;
    }

  // imc NO se inserta — es columna generada (ALWAYS) por PostgreSQL
    public boolean guardar(EvaluacionFisicaModelo e) {
        String sql = "INSERT INTO evaluaciones_fisicas "
                   + "(id_alumno, fecha_evaluacion, peso, altura, "
                   + "porcentaje_grasa, masa_muscular, observaciones, evaluador) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, e.getIdAlumno());
            ps.setDate(2, e.getFechaEvaluacion() != null
                    ? e.getFechaEvaluacion()
                    : new Date(System.currentTimeMillis()));
            ps.setBigDecimal(3, e.getPeso());
            ps.setBigDecimal(4, e.getAltura());
            ps.setBigDecimal(5, e.getPorcentajeGrasa());
            ps.setBigDecimal(6, e.getMasaMuscular());
            ps.setString(7, e.getObservaciones());
            ps.setString(8, e.getEvaluador());

            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) e.setIdEvaluacion(rs.getInt(1));
                }
                return true;
            }
        } catch (SQLException ex) {
            LOG.log(Level.SEVERE, "Error guardando evaluación", ex);
        }
        return false;
    }

  // imc NO se actualiza — es columna generada automáticamente
    public boolean actualizar(EvaluacionFisicaModelo e) {
        String sql = "UPDATE evaluaciones_fisicas SET "
                   + "id_alumno=?, fecha_evaluacion=?, peso=?, altura=?, "
                   + "porcentaje_grasa=?, masa_muscular=?, observaciones=?, evaluador=? "
                   + "WHERE id_evaluacion=?";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, e.getIdAlumno());
            ps.setDate(2, e.getFechaEvaluacion() != null
                    ? e.getFechaEvaluacion()
                    : new Date(System.currentTimeMillis()));
            ps.setBigDecimal(3, e.getPeso());
            ps.setBigDecimal(4, e.getAltura());
            ps.setBigDecimal(5, e.getPorcentajeGrasa());
            ps.setBigDecimal(6, e.getMasaMuscular());
            ps.setString(7, e.getObservaciones());
            ps.setString(8, e.getEvaluador());
            ps.setInt(9, e.getIdEvaluacion());

            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            LOG.log(Level.SEVERE, "Error actualizando evaluación ID: " + e.getIdEvaluacion(), ex);
            return false;
        }
    }

    public boolean eliminar(int id) {
        String sql = "DELETE FROM evaluaciones_fisicas WHERE id_evaluacion = ?";
        try (Connection con = Conexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error eliminando evaluación ID: " + id, e);
            return false;
        }
    }

    private EvaluacionFisicaModelo mapear(ResultSet rs) throws SQLException {
        EvaluacionFisicaModelo e = new EvaluacionFisicaModelo();
        e.setIdEvaluacion(rs.getInt("id_evaluacion"));
        e.setIdAlumno(rs.getInt("id_alumno"));
        e.setFechaEvaluacion(rs.getDate("fecha_evaluacion"));
        e.setPeso(rs.getBigDecimal("peso"));
        e.setAltura(rs.getBigDecimal("altura"));
        e.setImc(rs.getBigDecimal("imc")); //  sí se lee — solo no se escribe
        e.setPorcentajeGrasa(rs.getBigDecimal("porcentaje_grasa"));
        e.setMasaMuscular(rs.getBigDecimal("masa_muscular"));
        e.setObservaciones(rs.getString("observaciones"));
        e.setEvaluador(rs.getString("evaluador"));
        return e;
    }
}
