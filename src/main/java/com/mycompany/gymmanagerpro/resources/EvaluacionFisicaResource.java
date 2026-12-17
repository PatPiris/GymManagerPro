package com.mycompany.gymmanagerpro.resources;

import DAO.EvaluacionFisicaDAO;
import modelo.EvaluacionFisicaModelo;
import javax.ws.rs.*;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.util.List;

@Path("evaluaciones-fisicas")
public class EvaluacionFisicaResource {
    
    private EvaluacionFisicaDAO evaluacionDAO = new EvaluacionFisicaDAO();
    
    // GET /api/evaluaciones-fisicas - Listar todas las evaluaciones
    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public Response listar() {
        List<EvaluacionFisicaModelo> evaluaciones = evaluacionDAO.listar();
        return Response.ok(evaluaciones).build();
    }
    
    // GET /api/evaluaciones-fisicas/{id} - Obtener evaluación por ID
    @GET
    @Path("{id}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response obtener(@PathParam("id") int id) {
        EvaluacionFisicaModelo evaluacion = evaluacionDAO.findById(id);
        if (evaluacion == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity("{\"error\":\"Evaluación no encontrada\"}")
                    .build();
        }
        return Response.ok(evaluacion).build();
    }
    
    // GET /api/evaluaciones-fisicas/alumno/{idAlumno} - Listar evaluaciones por alumno
    @GET
    @Path("alumno/{idAlumno}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response listarPorAlumno(@PathParam("idAlumno") int idAlumno) {
        List<EvaluacionFisicaModelo> evaluaciones = evaluacionDAO.listarPorAlumno(idAlumno);
        return Response.ok(evaluaciones).build();
    }
    
    // GET /api/evaluaciones-fisicas/alumno/{idAlumno}/ultima - Obtener última evaluación
    @GET
    @Path("alumno/{idAlumno}/ultima")
    @Produces(MediaType.APPLICATION_JSON)
    public Response obtenerUltimaPorAlumno(@PathParam("idAlumno") int idAlumno) {
        EvaluacionFisicaModelo evaluacion = evaluacionDAO.findUltimaPorAlumno(idAlumno);
        if (evaluacion == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity("{\"error\":\"No hay evaluaciones para este alumno\"}")
                    .build();
        }
        return Response.ok(evaluacion).build();
    }
    
    // POST /api/evaluaciones-fisicas - Crear nueva evaluación
    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response crear(EvaluacionFisicaModelo evaluacion) {
        if (evaluacion.getIdAlumno() <= 0) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("{\"error\":\"El alumno es requerido\"}")
                    .build();
        }
        
        if (evaluacion.getPeso() == null || evaluacion.getPeso().compareTo(java.math.BigDecimal.ZERO) <= 0) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("{\"error\":\"El peso es requerido y debe ser mayor a 0\"}")
                    .build();
        }
        
        if (evaluacion.getAltura() == null || evaluacion.getAltura().compareTo(java.math.BigDecimal.ZERO) <= 0) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("{\"error\":\"La altura es requerida y debe ser mayor a 0\"}")
                    .build();
        }
        
        boolean success = evaluacionDAO.guardar(evaluacion);
        if (success) {
            // Recalcular IMC después de guardar para asegurar
            evaluacion.calcularIMC();
            return Response.status(Response.Status.CREATED).entity(evaluacion).build();
        } else {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("{\"error\":\"Error al crear evaluación\"}")
                    .build();
        }
    }
    
    // PUT /api/evaluaciones-fisicas/{id} - Actualizar evaluación
    @PUT
    @Path("{id}")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response actualizar(@PathParam("id") int id, EvaluacionFisicaModelo evaluacion) {
        evaluacion.setIdEvaluacion(id);
        EvaluacionFisicaModelo existente = evaluacionDAO.findById(id);
        
        if (existente == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity("{\"error\":\"Evaluación no encontrada\"}")
                    .build();
        }
        
        boolean success = evaluacionDAO.actualizar(evaluacion);
        if (success) {
            evaluacion.calcularIMC();
            return Response.ok(evaluacion).build();
        } else {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("{\"error\":\"Error al actualizar evaluación\"}")
                    .build();
        }
    }
    
    // DELETE /api/evaluaciones-fisicas/{id} - Eliminar evaluación
    @DELETE
    @Path("{id}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response eliminar(@PathParam("id") int id) {
        EvaluacionFisicaModelo existente = evaluacionDAO.findById(id);
        
        if (existente == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity("{\"error\":\"Evaluación no encontrada\"}")
                    .build();
        }
        
        boolean success = evaluacionDAO.eliminar(id);
        if (success) {
            return Response.ok("{\"mensaje\":\"Evaluación eliminada correctamente\"}").build();
        } else {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("{\"error\":\"Error al eliminar evaluación\"}")
                    .build();
        }
    }
}