package servlet;

import DAO.AlumnoDAO;
import modelo.AlumnoModelo;

import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet("/ia-planes")
public class GenerarPlanIAServlet extends HttpServlet {

    private final AlumnoDAO alumnoDAO = new AlumnoDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String idStr = request.getParameter("idAlumno");
        if (idStr == null || idStr.isEmpty()) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Falta el parámetro idAlumno");
            return;
        }

        try {
            int id_alumno = Integer.parseInt(idStr);
            // CORREGIDO: usar obtenerPorId en lugar de findById
            AlumnoModelo alumno = alumnoDAO.obtenerPorId(id_alumno);

            if (alumno == null) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND, "Alumno no encontrado");
                return;
            }

            request.setAttribute("alumno", alumno);
            request.getRequestDispatcher("generar-plan.jsp").forward(request, response);

        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "idAlumno inválido");
        }
    }
    

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String idStr = request.getParameter("idAlumno");
        if (idStr == null || idStr.isEmpty()) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Falta el parámetro idAlumno");
            return;
        }

        try {
            int idAlumno = Integer.parseInt(idStr);
          
            AlumnoModelo alumno = alumnoDAO.obtenerPorId(idAlumno);

            if (alumno == null) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND, "Alumno no encontrado");
                return;
            }

            // Aquí deberías generar y guardar el plan (entrenamiento y nutrición)
            // Por ejemplo:
            // PlanEntrenamientoDAO planDAO = new PlanEntrenamientoDAO();
            // planDAO.generarPlanParaAlumno(alumno);
            // PlanNutricionalDAO planNutriDAO = new PlanNutricionalDAO();
            // planNutriDAO.generarPlanParaAlumno(alumno);

            // Redirigir a la lista de alumnos (o al detalle)
            response.sendRedirect(request.getContextPath() + "/AlumnoServlet?accion=listar");

        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "idAlumno inválido");
        }
    }
}