package controller;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import DAO.AuditoriaDAO;
import DAO.LicenciaDAO;
import DAO.UsuarioDAO;
import modelo.UsuarioModelo;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

@WebServlet("/UsuarioServlet")
public class UsuarioServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(UsuarioServlet.class.getName());

    private final UsuarioDAO usuarioDAO = new UsuarioDAO();
    private final Gson       gson       = new Gson();

    // GET

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        prepararRespuestaJSON(response);
        String action = request.getParameter("action");
        LOG.info("GET UsuarioServlet action: " + action);

        try (PrintWriter out = response.getWriter()) {
            switch (defaultStr(action)) {
                case "listar":
                    listarUsuarios(out);
                    break;
                case "contar":
                    contarUsuarios(out);
                    break;
                case "buscar":
                    buscarUsuario(out, request, response);
                    break;
                case "eliminar":
                    eliminarUsuario(out, request, response);
                    break;
                default:
                    response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                    escribirError(out, "Acción no válida: " + action);
            }
        }
    }

    // POST

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        prepararRespuestaJSON(response);
        String action = request.getParameter("action");
        LOG.info("POST UsuarioServlet action: " + action);

        try (PrintWriter out = response.getWriter()) {
            switch (defaultStr(action)) {
                case "guardar":
                    guardarUsuario(out, request, response);
                    break;
                default:
                    response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                    escribirError(out, "Acción POST no válida: " + action);
            }
        }
    }

    // Handlers

    private void listarUsuarios(PrintWriter out) {
        try {
            List<UsuarioModelo> usuarios = usuarioDAO.listar();
            out.write(gson.toJson(usuarios));
            LOG.info("Usuarios listados: " + usuarios.size());
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error listando usuarios", e);
            escribirError(out, "Error al cargar usuarios");
        }
    }

    /**
     * Usa listar().size() porque el DAO no tiene contarActivos().
     * Si el DAO lo incorpora en el futuro, reemplazar por esa llamada.
     */
    private void contarUsuarios(PrintWriter out) {
        try {
            int total = usuarioDAO.listar().size();
            JsonObject json = new JsonObject();
            json.addProperty("total", total);
            out.write(gson.toJson(json));
            LOG.info("Total usuarios: " + total);
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error contando usuarios", e);
            escribirError(out, "Error al contar usuarios");
        }
    }

    private void buscarUsuario(PrintWriter out, HttpServletRequest request,
                               HttpServletResponse response) {
        int id = parsearId(request.getParameter("id"), out, response);
        if (id == -1) return;

        try {
            UsuarioModelo usuario = usuarioDAO.findById(id);
            if (usuario == null) {
                response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                escribirError(out, "Usuario no encontrado");
                return;
            }
            // No exponer el hash de la contraseña al frontend
            usuario.setPassword(null);
            out.write(gson.toJson(usuario));
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error buscando usuario ID: " + id, e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            escribirError(out, "Error al buscar usuario");
        }
    }

    private void eliminarUsuario(PrintWriter out, HttpServletRequest request,
                                 HttpServletResponse response) {
        int id = parsearId(request.getParameter("id"), out, response);
        if (id == -1) return;

        try {
            boolean ok = usuarioDAO.eliminar(id);
            if (ok) AuditoriaDAO.registrar(request, "usuarios", "ELIMINAR", id, "Usuario dado de baja (baja lógica)");
            JsonObject json = new JsonObject();
            json.addProperty("success", ok);
            if (!ok) json.addProperty("mensaje", "No se pudo eliminar el usuario");
            out.write(gson.toJson(json));
            LOG.info("Usuario eliminado ID: " + id + " | resultado: " + ok);
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error eliminando usuario ID: " + id, e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            escribirError(out, "Error al eliminar usuario");
        }
    }

    private void guardarUsuario(PrintWriter out, HttpServletRequest request,
                                HttpServletResponse response) {
        try {
            String idStr    = request.getParameter("id");
            String username = request.getParameter("username");
            String password = request.getParameter("password");
            String nombre   = request.getParameter("nombre");
            String apellido = request.getParameter("apellido");
            String email    = request.getParameter("email");
            String telefono = request.getParameter("telefono");
            String rol      = request.getParameter("rol");
            boolean activo  = "true".equals(request.getParameter("activo"));

            // Validación mínima
            if (username == null || username.trim().isEmpty()) {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                escribirError(out, "El nombre de usuario es obligatorio");
                return;
            }

            UsuarioModelo usuario = new UsuarioModelo();
            usuario.setUsername(username.trim());
            usuario.setNombre(nombre);
            usuario.setApellido(apellido);
            usuario.setEmail(email);
            usuario.setTelefono(telefono);
            usuario.setRol(rol);
            usuario.setActivo(activo);

            boolean esNuevo = (idStr == null || idStr.isEmpty() || idStr.equals("null"));
            boolean ok;

            // Licencia: la versión de demostración limita la cantidad de usuarios del personal
            if (esNuevo) {
                LicenciaDAO licenciaDAO = new LicenciaDAO();
                int limite = licenciaDAO.obtener().limiteUsuarios();
                if (limite >= 0 && licenciaDAO.contarUsuarios() >= limite) {
                    response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                    escribirError(out, "La versión de demostración permite hasta " + limite
                            + " usuarios. Active una licencia completa en Parámetros generales > Licencia.");
                    return;
                }
            }

            if (esNuevo) {
                // Nuevo usuario: la contraseña es obligatoria
                if (password == null || password.isEmpty()) {
                    response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                    escribirError(out, "La contraseña es obligatoria para nuevos usuarios");
                    return;
                }
                usuario.setPassword(password);
                ok = usuarioDAO.guardar(usuario);
                LOG.info("Usuario creado: " + username + " | resultado: " + ok);
            } else {
                usuario.setIdUsuario(Integer.parseInt(idStr));
                // Solo actualiza la contraseña si se envió una nueva
                if (password != null && !password.isEmpty()) {
                    usuario.setPassword(password);
                }
                ok = usuarioDAO.actualizar(usuario);
                LOG.info("Usuario actualizado ID: " + idStr + " | resultado: " + ok);
            }

            if (ok) {
                AuditoriaDAO.registrar(request, "usuarios", esNuevo ? "CREAR" : "EDITAR",
                        esNuevo ? usuario.getIdUsuario() : Integer.valueOf(idStr),
                        (esNuevo ? "Usuario creado: " : "Usuario editado: ") + username.trim() + " | Rol: " + rol);
            }
            JsonObject json = new JsonObject();
            json.addProperty("success", ok);
            if (!ok) json.addProperty("mensaje", "No se pudo guardar el usuario");
            out.write(gson.toJson(json));

        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error guardando usuario", e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            escribirError(out, "Error al guardar usuario");
        }
    }

    // Utilidades

    private void prepararRespuestaJSON(HttpServletResponse response) {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
    }

    private void escribirError(PrintWriter out, String mensaje) {
        JsonObject error = new JsonObject();
        error.addProperty("error", mensaje);
        out.write(gson.toJson(error));
    }

    private static String defaultStr(String value) {
        return value != null ? value : "";
    }

    private int parsearId(String idParam, PrintWriter out, HttpServletResponse response) {
        try {
            return Integer.parseInt(idParam);
        } catch (NumberFormatException e) {
            LOG.log(Level.WARNING, "ID inválido: " + idParam, e);
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            escribirError(out, "ID inválido: " + idParam);
            return -1;
        }
    }
}