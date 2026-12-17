package com.mycompany.gymmanagerpro.resources;

import DAO.AlimentoDAO;
import modelo.AlimentoModelo;
import javax.ws.rs.*;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.util.List;

@Path("alimentos")
public class AlimentoResource {
    
    private AlimentoDAO alimentoDAO = new AlimentoDAO();
    
    // GET /api/alimentos - Listar todos los alimentos
    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public Response listar() {
        List<AlimentoModelo> alimentos = alimentoDAO.listar();
        return Response.ok(alimentos).build();
    }
    
    // GET /api/alimentos/activos - Listar solo alimentos activos
    @GET
    @Path("activos")
    @Produces(MediaType.APPLICATION_JSON)
    public Response listarActivos() {
        List<AlimentoModelo> alimentos = alimentoDAO.listarActivos();
        return Response.ok(alimentos).build();
    }
    
    // GET /api/alimentos/{id} - Obtener alimento por ID
    @GET
    @Path("{id}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response obtener(@PathParam("id") int id) {
        AlimentoModelo alimento = alimentoDAO.findById(id);
        if (alimento == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity("{\"error\":\"Alimento no encontrado\"}")
                    .build();
        }
        return Response.ok(alimento).build();
    }
    
    // GET /api/alimentos/categoria/{categoria} - Listar por categoría
    @GET
    @Path("categoria/{categoria}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response listarPorCategoria(@PathParam("categoria") String categoria) {
        List<AlimentoModelo> alimentos = alimentoDAO.listarPorCategoria(categoria);
        return Response.ok(alimentos).build();
    }
    
    // GET /api/alimentos/nombre/{nombre} - Buscar por nombre
    @GET
    @Path("nombre/{nombre}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response buscarPorNombre(@PathParam("nombre") String nombre) {
        AlimentoModelo alimento = alimentoDAO.findByNombre(nombre);
        if (alimento == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity("{\"error\":\"Alimento no encontrado\"}")
                    .build();
        }
        return Response.ok(alimento).build();
    }
    
    // POST /api/alimentos - Crear nuevo alimento
    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response crear(AlimentoModelo alimento) {
        if (alimento.getNombre() == null || alimento.getNombre().isEmpty()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("{\"error\":\"El nombre es requerido\"}")
                    .build();
        }
        
        if (alimento.getCategoria() == null || alimento.getCategoria().isEmpty()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("{\"error\":\"La categoría es requerida\"}")
                    .build();
        }
        
        boolean success = alimentoDAO.guardar(alimento);
        if (success) {
            return Response.status(Response.Status.CREATED).entity(alimento).build();
        } else {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("{\"error\":\"Error al crear alimento\"}")
                    .build();
        }
    }
    
    // PUT /api/alimentos/{id} - Actualizar alimento
    @PUT
    @Path("{id}")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response actualizar(@PathParam("id") int id, AlimentoModelo alimento) {
        alimento.setIdAlimento(id);
        AlimentoModelo existente = alimentoDAO.findById(id);
        
        if (existente == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity("{\"error\":\"Alimento no encontrado\"}")
                    .build();
        }
        
        boolean success = alimentoDAO.actualizar(alimento);
        if (success) {
            return Response.ok(alimento).build();
        } else {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("{\"error\":\"Error al actualizar alimento\"}")
                    .build();
        }
    }
    
    // DELETE /api/alimentos/{id} - Eliminar alimento
    @DELETE
    @Path("{id}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response eliminar(@PathParam("id") int id) {
        AlimentoModelo existente = alimentoDAO.findById(id);
        
        if (existente == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity("{\"error\":\"Alimento no encontrado\"}")
                    .build();
        }
        
        boolean success = alimentoDAO.eliminar(id);
        if (success) {
            return Response.ok("{\"mensaje\":\"Alimento eliminado correctamente\"}").build();
        } else {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("{\"error\":\"Error al eliminar alimento\"}")
                    .build();
        }
    }
}