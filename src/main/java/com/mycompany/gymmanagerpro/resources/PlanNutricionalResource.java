package com.mycompany.gymmanagerpro.resources;

import DAO.PlanNutricionalDAO;  
import modelo.PlanNutricionalModelo;
import javax.ws.rs.*;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.util.List;

@Path("planes-nutricionales")
public class PlanNutricionalResource {

    private final PlanNutricionalDAO planDAO = new PlanNutricionalDAO();

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public Response listar() {
        List<PlanNutricionalModelo> planes = planDAO.listar();
        return Response.ok(planes).build();
    }

    @GET
    @Path("activos")
    @Produces(MediaType.APPLICATION_JSON)
    public Response listarActivos() {
        List<PlanNutricionalModelo> planes = planDAO.listarActivos();
        return Response.ok(planes).build();
    }

    @GET
    @Path("{id}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response obtener(@PathParam("id") int id) {
        PlanNutricionalModelo plan = planDAO.findById(id);
        if (plan == null)
            return Response.status(Response.Status.NOT_FOUND)
                    .entity("{\"error\":\"Plan nutricional no encontrado\"}").build();
        return Response.ok(plan).build();
    }

    @GET
    @Path("alumno/{idAlumno}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response listarPorAlumno(@PathParam("idAlumno") int idAlumno) {
        return Response.ok(planDAO.listarPorAlumno(idAlumno)).build();
    }

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response crear(PlanNutricionalModelo plan) {
        if (plan.getIdAlumno() <= 0)
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("{\"error\":\"El alumno es requerido\"}").build();
        if (plan.getNombre() == null || plan.getNombre().isEmpty())
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("{\"error\":\"El nombre es requerido\"}").build();
        if (plan.getCaloriasDiarias() == null)
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("{\"error\":\"Las calorías son requeridas\"}").build();

        boolean ok = planDAO.guardar(plan);
        return ok ? Response.status(Response.Status.CREATED).entity(plan).build()
                  : Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                            .entity("{\"error\":\"Error al crear plan\"}").build();
    }

    @PUT
    @Path("{id}")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response actualizar(@PathParam("id") int id, PlanNutricionalModelo plan) {
        plan.setIdPlanNutricional(id);
        if (planDAO.findById(id) == null)
            return Response.status(Response.Status.NOT_FOUND)
                    .entity("{\"error\":\"Plan no encontrado\"}").build();
        boolean ok = planDAO.actualizar(plan);
        return ok ? Response.ok(plan).build()
                  : Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                            .entity("{\"error\":\"Error al actualizar\"}").build();
    }

    @DELETE
    @Path("{id}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response eliminar(@PathParam("id") int id) {
        if (planDAO.findById(id) == null)
            return Response.status(Response.Status.NOT_FOUND)
                    .entity("{\"error\":\"Plan no encontrado\"}").build();
        boolean ok = planDAO.eliminar(id);
        return ok ? Response.ok("{\"mensaje\":\"Eliminado correctamente\"}").build()
                  : Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                            .entity("{\"error\":\"Error al eliminar\"}").build();
    }
}
