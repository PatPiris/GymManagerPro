package com.mycompany.gymmanagerpro.resources;

import DAO.EjercicioDAO;
import modelo.EjercicioModelo;
import javax.ws.rs.*;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.util.List;

@Path("ejercicios")
public class EjercicioResource {
    
    private EjercicioDAO ejercicioDAO = new EjercicioDAO();
    
    // GET /api/ejercicios - Listar todos los ejercicios
    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public Response listar() {
        List<EjercicioModelo> ejercicios = ejercicioDAO.listar();
        return Response.ok(ejercicios).build();
    }
    
    // GET /api/ejercicios/activos - Listar solo ejercicios activos
    @GET
    @Path("activos")
    @Produces(MediaType.APPLICATION_JSON)
    public Response listarActivos() {
        List<EjercicioModelo> ejercicios = ejercicioDAO.listarActivos();
        return Response.ok(ejercicios).build();
    }
    
    // GET /api/ejercicios/{id} - Obtener ejercicio por ID
    @GET
    @Path("{id}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response obtener(@PathParam("id") int id) {
        EjercicioModelo ejercicio = ejercicioDAO.findById(id);
        if (ejercicio == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity("{\"error\":\"Ejercicio no encontrado\"}")
                    .build();
        }
        return Response.ok(ejercicio).build();
    }
    
    // GET /api/ejercicios/grupo/{grupoMuscular} - Listar por grupo muscular
    @GET
    @Path("grupo/{grupoMuscular}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response listarPorGrupoMuscular(@PathParam("grupoMuscular") String grupoMuscular) {
        List<EjercicioModelo> ejercicios = ejercicioDAO.listarPorGrupoMuscular(grupoMuscular);
        return Response.ok(ejercicios).build();
    }
    
    // GET /api/ejercicios/nivel/{nivel} - Listar por nivel
    @GET
    @Path("nivel/{nivel}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response listarPorNivel(@PathParam("nivel") String nivel) {
        List<EjercicioModelo> ejercicios = ejercicioDAO.listarPorNivel(nivel);
        return Response.ok(ejercicios).build();
    }
    
    // GET /api/ejercicios/nombre/{nombre} - Buscar por nombre
    @GET
    @Path("nombre/{nombre}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response buscarPorNombre(@PathParam("nombre") String nombre) {
        EjercicioModelo ejercicio = ejercicioDAO.findByNombre(nombre);
        if (ejercicio == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity("{\"error\":\"Ejercicio no encontrado\"}")
                    .build();
        }
        return Response.ok(ejercicio).build();
    }
    
    // POST /api/ejercicios - Crear nuevo ejercicio
    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response crear(EjercicioModelo ejercicio) {
        if (ejercicio.getNombre() == null || ejercicio.getNombre().isEmpty()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("{\"error\":\"El nombre es requerido\"}")
                    .build();
        }
        
        if (ejercicio.getGrupoMuscular() == null || ejercicio.getGrupoMuscular().isEmpty()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("{\"error\":\"El grupo muscular es requerido\"}")
                    .build();
        }
        
        boolean success = ejercicioDAO.guardar(ejercicio);
        if (success) {
            return Response.status(Response.Status.CREATED).entity(ejercicio).build();
        } else {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("{\"error\":\"Error al crear ejercicio\"}")
                    .build();
        }
    }
    
    // PUT /api/ejercicios/{id} - Actualizar ejercicio
    @PUT
    @Path("{id}")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response actualizar(@PathParam("id") int id, EjercicioModelo ejercicio) {
        ejercicio.setIdEjercicio(id);
        EjercicioModelo existente = ejercicioDAO.findById(id);
        
        if (existente == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity("{\"error\":\"Ejercicio no encontrado\"}")
                    .build();
        }
        
        boolean success = ejercicioDAO.actualizar(ejercicio);
        if (success) {
            return Response.ok(ejercicio).build();
        } else {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("{\"error\":\"Error al actualizar ejercicio\"}")
                    .build();
        }
    }
    
    // DELETE /api/ejercicios/{id} - Eliminar ejercicio
    @DELETE
    @Path("{id}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response eliminar(@PathParam("id") int id) {
        EjercicioModelo existente = ejercicioDAO.findById(id);
        
        if (existente == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity("{\"error\":\"Ejercicio no encontrado\"}")
                    .build();
        }
        
        boolean success = ejercicioDAO.eliminar(id);
        if (success) {
            return Response.ok("{\"mensaje\":\"Ejercicio eliminado correctamente\"}").build();
        } else {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("{\"error\":\"Error al eliminar ejercicio\"}")
                    .build();
        }
    }
}