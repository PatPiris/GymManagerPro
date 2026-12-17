package com.mycompany.gymmanagerpro.resources;

import DAO.PlanEntrenamientoDAO;
import modelo.PlanEntrenamientoModelo;
import javax.ws.rs.*;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.util.List;

@Path("planes-entrenamiento")
public class PlanEntrenamientoResource {
    
    private PlanEntrenamientoDAO planDAO = new PlanEntrenamientoDAO();
    
    // GET /api/planes-entrenamiento - Listar todos los planes
    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public Response listar() {
        List<PlanEntrenamientoModelo> planes = planDAO.listar();
        return Response.ok(planes).build();
    }
    
    // GET /api/planes-entrenamiento/activos - Listar solo planes activos
    @GET
    @Path("activos")
    @Produces(MediaType.APPLICATION_JSON)
    public Response listarActivos() {
        List<PlanEntrenamientoModelo> planes = planDAO.listarActivos();
        return Response.ok(planes).build();
    }
    
    // GET /api/planes-entrenamiento/{id} - Obtener plan por ID
    @GET
    @Path("{id}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response obtener(@PathParam("id") int id) {
        PlanEntrenamientoModelo plan = planDAO.findById(id);
        if (plan == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity("{\"error\":\"Plan no encontrado\"}")
                    .build();
        }
        return Response.ok(plan).build();
    }
    
    // GET /api/planes-entrenamiento/alumno/{idAlumno} - Listar planes por alumno
    @GET
    @Path("alumno/{idAlumno}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response listarPorAlumno(@PathParam("idAlumno") int idAlumno) {
        List<PlanEntrenamientoModelo> planes = planDAO.listarPorAlumno(idAlumno);
        return Response.ok(planes).build();
    }
    
    // POST /api/planes-entrenamiento - Crear nuevo plan
    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response crear(PlanEntrenamientoModelo plan) {
        if (plan.getIdAlumno() <= 0) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("{\"error\":\"El alumno es requerido\"}")
                    .build();
        }
        
        if (plan.getNombre() == null || plan.getNombre().isEmpty()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("{\"error\":\"El nombre del plan es requerido\"}")
                    .build();
        }
        
        boolean success = planDAO.guardar(plan);
        if (success) {
            return Response.status(Response.Status.CREATED).entity(plan).build();
        } else {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("{\"error\":\"Error al crear plan\"}")
                    .build();
        }
    }
    
    // PUT /api/planes-entrenamiento/{id} - Actualizar plan
    @PUT
    @Path("{id}")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response actualizar(@PathParam("id") int id, PlanEntrenamientoModelo plan) {
        plan.setIdPlanEntrenamiento(id);
        PlanEntrenamientoModelo existente = planDAO.findById(id);
        
        if (existente == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity("{\"error\":\"Plan no encontrado\"}")
                    .build();
        }
        
        boolean success = planDAO.actualizar(plan);
        if (success) {
            return Response.ok(plan).build();
        } else {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("{\"error\":\"Error al actualizar plan\"}")
                    .build();
        }
    }
    
    // DELETE /api/planes-entrenamiento/{id} - Eliminar plan
    @DELETE
    @Path("{id}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response eliminar(@PathParam("id") int id) {
        PlanEntrenamientoModelo existente = planDAO.findById(id);
        
        if (existente == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity("{\"error\":\"Plan no encontrado\"}")
                    .build();
        }
        
        boolean success = planDAO.eliminar(id);
        if (success) {
            return Response.ok("{\"mensaje\":\"Plan eliminado correctamente\"}").build();
        } else {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("{\"error\":\"Error al eliminar plan\"}")
                    .build();
        }
    }
}