package com.mycompany.gymmanagerpro.resources;

import DAO.ReglaIaDAO;
import modelo.ReglaIaModelo;
import javax.ws.rs.*;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.util.List;

@Path("reglas-ia")
public class ReglaIaResource {
    
    private ReglaIaDAO reglaDAO = new ReglaIaDAO();
    
    // GET /api/reglas-ia - Listar todas las reglas
    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public Response listar() {
        List<ReglaIaModelo> reglas = reglaDAO.listar();
        return Response.ok(reglas).build();
    }
    
    // GET /api/reglas-ia/activas - Listar solo reglas activas
    @GET
    @Path("activas")
    @Produces(MediaType.APPLICATION_JSON)
    public Response listarActivas() {
        List<ReglaIaModelo> reglas = reglaDAO.listarActivas();
        return Response.ok(reglas).build();
    }
    
    // GET /api/reglas-ia/{id} - Obtener regla por ID
    @GET
    @Path("{id}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response obtener(@PathParam("id") int id) {
        ReglaIaModelo regla = reglaDAO.findById(id);
        if (regla == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity("{\"error\":\"Regla no encontrada\"}")
                    .build();
        }
        return Response.ok(regla).build();
    }
    
    // GET /api/reglas-ia/objetivo/{objetivo} - Listar reglas por objetivo
    @GET
    @Path("objetivo/{objetivo}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response listarPorObjetivo(@PathParam("objetivo") String objetivo) {
        List<ReglaIaModelo> reglas = reglaDAO.listarPorObjetivo(objetivo);
        return Response.ok(reglas).build();
    }
    
    // GET /api/reglas-ia/nombre/{nombre} - Buscar por nombre
    @GET
    @Path("nombre/{nombre}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response buscarPorNombre(@PathParam("nombre") String nombre) {
        ReglaIaModelo regla = reglaDAO.findByNombre(nombre);
        if (regla == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity("{\"error\":\"Regla no encontrada\"}")
                    .build();
        }
        return Response.ok(regla).build();
    }
    
    // POST /api/reglas-ia - Crear nueva regla
    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response crear(ReglaIaModelo regla) {
        if (regla.getNombreRegla() == null || regla.getNombreRegla().isEmpty()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("{\"error\":\"El nombre de la regla es requerido\"}")
                    .build();
        }
        
        // Verificar si ya existe
        ReglaIaModelo existente = reglaDAO.findByNombre(regla.getNombreRegla());
        if (existente != null) {
            return Response.status(Response.Status.CONFLICT)
                    .entity("{\"error\":\"Ya existe una regla con ese nombre\"}")
                    .build();
        }
        
        boolean success = reglaDAO.guardar(regla);
        if (success) {
            return Response.status(Response.Status.CREATED).entity(regla).build();
        } else {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("{\"error\":\"Error al crear regla\"}")
                    .build();
        }
    }
    
    // PUT /api/reglas-ia/{id} - Actualizar regla
    @PUT
    @Path("{id}")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response actualizar(@PathParam("id") int id, ReglaIaModelo regla) {
        regla.setIdRegla(id);
        ReglaIaModelo existente = reglaDAO.findById(id);
        
        if (existente == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity("{\"error\":\"Regla no encontrada\"}")
                    .build();
        }
        
        boolean success = reglaDAO.actualizar(regla);
        if (success) {
            return Response.ok(regla).build();
        } else {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("{\"error\":\"Error al actualizar regla\"}")
                    .build();
        }
    }
    
    // DELETE /api/reglas-ia/{id} - Eliminar regla
    @DELETE
    @Path("{id}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response eliminar(@PathParam("id") int id) {
        ReglaIaModelo existente = reglaDAO.findById(id);
        
        if (existente == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity("{\"error\":\"Regla no encontrada\"}")
                    .build();
        }
        
        boolean success = reglaDAO.eliminar(id);
        if (success) {
            return Response.ok("{\"mensaje\":\"Regla eliminada correctamente\"}").build();
        } else {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("{\"error\":\"Error al eliminar regla\"}")
                    .build();
        }
    }
}