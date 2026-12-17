package com.mycompany.gymmanagerpro.resources;

import DAO.UsuarioDAO;
import modelo.UsuarioModelo;
import javax.ws.rs.*;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Path("usuarios")
public class UsuarioResource {
    
    private UsuarioDAO usuarioDAO = new UsuarioDAO();
    
    // GET /api/usuarios - Listar todos los usuarios
    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public Response listar() {
        List<UsuarioModelo> usuarios = usuarioDAO.listar();
        // Ocultar contraseñas
        usuarios.forEach(u -> u.setPassword(null));
        return Response.ok(usuarios).build();
    }
    
    // GET /api/usuarios/{id} - Obtener usuario por ID
    @GET
    @Path("{id}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response obtener(@PathParam("id") int id) {
        UsuarioModelo usuario = usuarioDAO.findById(id);
        if (usuario == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity("{\"error\":\"Usuario no encontrado\"}")
                    .build();
        }
        usuario.setPassword(null);
        return Response.ok(usuario).build();
    }
    
    // GET /api/usuarios/username/{username} - Buscar por username
    @GET
    @Path("username/{username}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response buscarPorUsername(@PathParam("username") String username) {
        UsuarioModelo usuario = usuarioDAO.findByUsername(username);
        if (usuario == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity("{\"error\":\"Usuario no encontrado\"}")
                    .build();
        }
        usuario.setPassword(null);
        return Response.ok(usuario).build();
    }
    
    // POST /api/usuarios/login - Autenticación
    @POST
    @Path("login")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response login(Map<String, String> credenciales) {
        String username = credenciales.get("username");
        String password = credenciales.get("password");
        
        if (username == null || password == null) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("{\"error\":\"Username y password requeridos\"}")
                    .build();
        }
        
        UsuarioModelo usuario = usuarioDAO.autenticar(username, password);
        
        if (usuario == null) {
            return Response.status(Response.Status.UNAUTHORIZED)
                    .entity("{\"error\":\"Credenciales inválidas\"}")
                    .build();
        }
        
        // Actualizar último acceso
        usuarioDAO.actualizarUltimoAcceso(usuario.getIdUsuario());
        
        // No enviar la contraseña
        usuario.setPassword(null);
        
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("usuario", usuario);
        
        return Response.ok(response).build();
    }
    
    // POST /api/usuarios - Crear nuevo usuario
    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response crear(UsuarioModelo usuario) {
        if (usuario.getUsername() == null || usuario.getUsername().isEmpty()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("{\"error\":\"El username es requerido\"}")
                    .build();
        }
        
        if (usuario.getPassword() == null || usuario.getPassword().isEmpty()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("{\"error\":\"La contraseña es requerida\"}")
                    .build();
        }
        
        // Verificar si ya existe
        UsuarioModelo existente = usuarioDAO.findByUsername(usuario.getUsername());
        if (existente != null) {
            return Response.status(Response.Status.CONFLICT)
                    .entity("{\"error\":\"El username ya existe\"}")
                    .build();
        }
        
        boolean success = usuarioDAO.guardar(usuario);
        if (success) {
            usuario.setPassword(null);
            return Response.status(Response.Status.CREATED).entity(usuario).build();
        } else {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("{\"error\":\"Error al crear usuario\"}")
                    .build();
        }
    }
    
    // PUT /api/usuarios/{id} - Actualizar usuario
    @PUT
    @Path("{id}")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response actualizar(@PathParam("id") int id, UsuarioModelo usuario) {
        usuario.setIdUsuario(id);
        UsuarioModelo existente = usuarioDAO.findById(id);
        
        if (existente == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity("{\"error\":\"Usuario no encontrado\"}")
                    .build();
        }
        
        boolean success = usuarioDAO.actualizar(usuario);
        if (success) {
            usuario.setPassword(null);
            return Response.ok(usuario).build();
        } else {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("{\"error\":\"Error al actualizar usuario\"}")
                    .build();
        }
    }
    
    // DELETE /api/usuarios/{id} - Eliminar usuario
    @DELETE
    @Path("{id}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response eliminar(@PathParam("id") int id) {
        UsuarioModelo existente = usuarioDAO.findById(id);
        
        if (existente == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity("{\"error\":\"Usuario no encontrado\"}")
                    .build();
        }
        
        boolean success = usuarioDAO.eliminar(id);
        if (success) {
            return Response.ok("{\"mensaje\":\"Usuario eliminado correctamente\"}").build();
        } else {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("{\"error\":\"Error al eliminar usuario\"}")
                    .build();
        }
    }
}