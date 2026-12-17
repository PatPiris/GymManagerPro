package com.mycompany.gymmanagerpro.resources;

import DAO.DetallePlanNutricionalDAO;
import modelo.DetallePlanNutricionalModelo;
import javax.ws.rs.*;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.util.List;

@Path("detalle-planes-nutricionales")
public class DetallePlanNutricionalResource {
    
    private DetallePlanNutricionalDAO detalleDAO = new DetallePlanNutricionalDAO();
    
    // GET /api/detalle-planes-nutricionales - Listar todos los detalles
    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public Response listar() {
        List<DetallePlanNutricionalModelo> detalles = detalleDAO.listar();
        return Response.ok(detalles).build();
    }
    
    // GET /api/detalle-planes-nutricionales/{id} - Obtener detalle por ID
    @GET
    @Path("{id}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response obtener(@PathParam("id") int id) {
        DetallePlanNutricionalModelo detalle = detalleDAO.findById(id);
        if (detalle == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity("{\"error\":\"Detalle no encontrado\"}")
                    .build();
        }
        return Response.ok(detalle).build();
    }
    
    // GET /api/detalle-planes-nutricionales/plan/{idPlan} - Listar por plan
    @GET
    @Path("plan/{idPlan}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response listarPorPlan(@PathParam("idPlan") int idPlan) {
        List<DetallePlanNutricionalModelo> detalles = detalleDAO.listarPorPlan(idPlan);
        return Response.ok(detalles).build();
    }
    
    // GET /api/detalle-planes-nutricionales/plan/{idPlan}/comida/{comida} - Listar por plan y comida
    @GET
    @Path("plan/{idPlan}/comida/{comida}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response listarPorPlanYComida(@PathParam("idPlan") int idPlan, @PathParam("comida") String comida) {
        List<DetallePlanNutricionalModelo> detalles = detalleDAO.listarPorComida(idPlan, comida);
        return Response.ok(detalles).build();
    }
    
    // POST /api/detalle-planes-nutricionales - Crear nuevo detalle
    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response crear(DetallePlanNutricionalModelo detalle) {
        if (detalle.getIdPlanNutricional() <= 0) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("{\"error\":\"El plan nutricional es requerido\"}")
                    .build();
        }
        
        if (detalle.getIdAlimento() <= 0) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("{\"error\":\"El alimento es requerido\"}")
                    .build();
        }
        
        if (detalle.getComida() == null || detalle.getComida().isEmpty()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("{\"error\":\"La comida es requerida (Desayuno, Almuerzo, etc.)\"}")
                    .build();
        }
        
        if (detalle.getCantidad() == null || detalle.getCantidad().compareTo(java.math.BigDecimal.ZERO) <= 0) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("{\"error\":\"La cantidad debe ser mayor a 0\"}")
                    .build();
        }
        
        if (detalle.getOrdenComida() < 0) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("{\"error\":\"El orden de comida es requerido\"}")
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
    
    // PUT /api/detalle-planes-nutricionales/{id} - Actualizar detalle
    @PUT
    @Path("{id}")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response actualizar(@PathParam("id") int id, DetallePlanNutricionalModelo detalle) {
        detalle.setIdDetalle(id);
        DetallePlanNutricionalModelo existente = detalleDAO.findById(id);
        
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
    
    // DELETE /api/detalle-planes-nutricionales/{id} - Eliminar detalle
    @DELETE
    @Path("{id}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response eliminar(@PathParam("id") int id) {
        DetallePlanNutricionalModelo existente = detalleDAO.findById(id);
        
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
    
    // DELETE /api/detalle-planes-nutricionales/plan/{idPlan} - Eliminar todos los detalles de un plan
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