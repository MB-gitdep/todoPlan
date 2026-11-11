package fr.exemple.todoplan.servlet;

import fr.exemple.todoplan.dao.ProjectDao;
import fr.exemple.todoplan.exception.DataAccessException;
import fr.exemple.todoplan.exception.ValidationException;
import fr.exemple.todoplan.model.ProjectColor;
import fr.exemple.todoplan.model.ProjectStatus;
import fr.exemple.todoplan.model.SessionUser;
import fr.exemple.todoplan.service.Settings;
import fr.exemple.todoplan.util.Validation;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;

/**
 * Liste des projets (GET) et création d'un projet (POST).
 */
@WebServlet(name = "ProjectsServlet", urlPatterns = "/projects")
public class ProjectsServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private final transient ProjectDao projectDao = new ProjectDao();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        show(request, response, HttpServletResponse.SC_OK);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        SessionUser user = Servlets.user(request);
        try {
            if (!"create".equals(request.getParameter("action"))) {
                throw new ValidationException("Action inconnue.");
            }
            String name = Validation.name(request.getParameter("name"));
            String description = Validation.description(request.getParameter("description"));
            ProjectStatus status = Validation.enumValue(ProjectStatus.class, request.getParameter("status"), "Statut");
            ProjectColor color = Validation.enumValue(ProjectColor.class, request.getParameter("color"), "Couleur");
            LocalDate start = Validation.optionalDate(request.getParameter("startDate"), "Début");
            LocalDate due = Validation.optionalDate(request.getParameter("dueDate"), "Fin prévue");
            Validation.dateOrder(start, due);
            // Plafond par utilisateur (réglable) : évite qu'un compte remplisse la base
            int maxProjects = Settings.current().getLimitProjects();
            if (projectDao.countByOwner(user.getId()) >= maxProjects) {
                throw new ValidationException("Limite de " + maxProjects + " projets atteinte.");
            }
            long id = projectDao.create(user.getId(), name, description, status, color, start, due);
            response.sendRedirect(request.getContextPath() + "/project?id=" + id);
        } catch (ValidationException e) {
            request.setAttribute("error", e.getMessage());
            show(request, response, HttpServletResponse.SC_BAD_REQUEST);
        } catch (DataAccessException e) {
            throw new ServletException("Erreur technique pendant la création d'un projet", e);
        }
    }

    private void show(HttpServletRequest request, HttpServletResponse response, int status)
            throws ServletException, IOException {
        try {
            request.setAttribute("projects", projectDao.findByOwner(Servlets.user(request).getId()));
        } catch (DataAccessException e) {
            throw new ServletException("Erreur technique pendant la lecture des projets", e);
        }
        request.setAttribute("colors", ProjectColor.values());
        request.setAttribute("projectStatuses", ProjectStatus.values());
        response.setStatus(status);
        Servlets.forward(request, response, "projects");
    }
}
