package com.mycompany.gymmanagerpro.resources;

import DAO.DetallePlanEntrenamientoDAO;
import modelo.DetallePlanEntrenamientoModelo;
import javax.ws.rs.*;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.util.List;

@Path("detalle-planes-entrenamiento")
public class DetallePlanEntrenamientoResource {
    
    private DetallePlanEntrenamientoDAO detalleDAO = new DetallePlanEntrenamientoDAO();
    
    // GET /api/detalle-planes-entrenamiento - Listar todos los detalles
    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public Response listar() {
        List<DetallePlanEntrenamientoModelo> detalles = detalleDAO.listar();
        return Response.ok(detalles).build();
    }
    
    // GET /api/detalle-planes-entrenamiento/{id} - Obtener detalle por ID
    @GET
    @Path("{id}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response obtener(@PathParam("id") int id) {
        DetallePlanEntrenamientoModelo detalle = detalleDAO.findById(id);
        if (detalle == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity("{\"error\":\"Detalle no encontrado\"}")
                    .build();
        }
        return Response.ok(detalle).build();
    }
    
    // GET /api/detalle-planes-entrenamiento/plan/{idPlan} - Listar por plan
    @GET
    @Path("plan/{idPlan}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response listarPorPlan(@PathParam("idPlan") int idPlan) {
        List<DetallePlanEntrenamientoModelo> detalles = detalleDAO.listarPorPlan(idPlan);
        return Response.ok(detalles).build();
    }
    
    // GET /api/detalle-planes-entrenamiento/plan/{idPlan}/dia/{diaSemana} - Listar por plan y día
    @GET
    @Path("plan/{idPlan}/dia/{diaSemana}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response listarPorPlanYDia(@PathParam("idPlan") int idPlan, @PathParam("diaSemana") int diaSemana) {
        List<DetallePlanEntrenamientoModelo> detalles = detalleDAO.listarPorDia(idPlan, diaSemana);
        return Response.ok(detalles).build();
    }
    
    // POST /api/detalle-planes-entrenamiento - Crear nuevo detalle
    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response crear(DetallePlanEntrenamientoModelo detalle) {
        if (detalle.getIdPlanEntrenamiento() <= 0) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("{\"error\":\"El plan de entrenamiento es requerido\"}")
                    .build();
        }
        
        if (detalle.getIdEjercicio() <= 0) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("{\"error\":\"El ejercicio es requerido\"}")
                    .build();
        }
        
        if (detalle.getDiaSemana() < 1 || detalle.getDiaSemana() > 7) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("{\"error\":\"El día debe ser entre 1 (Lunes) y 7 (Domingo)\"}")
                    .build();
        }
        
        if (detalle.getSeries() <= 0) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("{\"error\":\"El número de series debe ser mayor a 0\"}")
                    .build();
        }
        
        if (detalle.getRepeticiones() <= 0) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("{\"error\":\"El número de repeticiones debe ser mayor a 0\"}")
                    .build();
        }
        
        boolean success = detalleDAO.guardar(detalle);
        if (success) {
            return Response.status(Response.Status.CREATED).entity(detalle).build();
        } else {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("{\"error\":\"Error al crear detalle\"}")
                    .build();
        }
    }
    
    // PUT /api/detalle-planes-entrenamiento/{id} - Actualizar detalle
    @PUT
    @Path("{id}")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response actualizar(@PathParam("id") int id, DetallePlanEntrenamientoModelo detalle) {
        detalle.setIdDetalle(id);
        DetallePlanEntrenamientoModelo existente = detalleDAO.findById(id);
        
        if (existente == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity("{\"error\":\"Detalle no encontrado\"}")
                    .build();
        }
        
        boolean success = detalleDAO.actualizar(detalle);
        if (success) {
            return Response.ok(detalle).build();
        } else {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("{\"error\":\"Error al actualizar detalle\"}")
                    .build();
        }
    }
    
    // DELETE /api/detalle-planes-entrenamiento/{id} - Eliminar detalle
    @DELETE
    @Path("{id}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response eliminar(@PathParam("id") int id) {
        DetallePlanEntrenamientoModelo existente = detalleDAO.findById(id);
        
        if (existente == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity("{\"error\":\"Detalle no encontrado\"}")
                    .build();
        }
        
        boolean success = detalleDAO.eliminar(id);
        if (success) {
            return Response.ok("{\"mensaje\":\"Detalle eliminado correctamente\"}").build();
        } else {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("{\"error\":\"Error al eliminar detalle\"}")
                    .build();
        }
    }
    
    // DELETE /api/detalle-planes-entrenamiento/plan/{idPlan} - Eliminar todos los detalles de un plan
    @DELETE
    @Path("plan/{idPlan}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response eliminarPorPlan(@PathParam("idPlan") int idPlan) {
        boolean success = detalleDAO.eliminarPorPlan(idPlan);
        if (success) {
            return Response.ok("{\"mensaje\":\"Detalles del plan eliminados correctamente\"}").build();
        } else {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("{\"error\":\"Error al eliminar detalles del plan\"}")
                    .build();
        }
    }
}