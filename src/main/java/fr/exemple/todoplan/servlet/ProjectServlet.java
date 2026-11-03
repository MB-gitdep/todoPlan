package fr.exemple.todoplan.servlet;

import fr.exemple.todoplan.dao.ProjectDao;
import fr.exemple.todoplan.dao.TaskDao;
import fr.exemple.todoplan.exception.DataAccessException;
import fr.exemple.todoplan.exception.ValidationException;
import fr.exemple.todoplan.model.Project;
import fr.exemple.todoplan.model.ProjectColor;
import fr.exemple.todoplan.model.ProjectStatus;
import fr.exemple.todoplan.model.SessionUser;
import fr.exemple.todoplan.model.TaskFilter;
import fr.exemple.todoplan.util.Dates;
import fr.exemple.todoplan.util.Logs;
import fr.exemple.todoplan.util.Validation;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * Détail d'un projet (GET {@code /project?id=}), modification et suppression (POST).
 * Un projet inexistant OU appartenant à un autre utilisateur donne la même réponse : 404.
 */
@WebServlet(name = "ProjectServlet", urlPatterns = "/project")
public class ProjectServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = Logger.getLogger(ProjectServlet.class.getName());

    private final transient ProjectDao projectDao = new ProjectDao();
    private final transient TaskDao taskDao = new TaskDao();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        SessionUser user = Servlets.user(request);
        try {
            Optional<Project> project = projectDao.findById(Servlets.requiredId(request, "id"), user.getId());
            if (project.isEmpty()) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            show(request, response, project.get(), HttpServletResponse.SC_OK);
        } catch (ValidationException e) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
        } catch (DataAccessException e) {
            throw new ServletException("Erreur technique pendant la lecture d'un projet", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        SessionUser user = Servlets.user(request);
        try {
            long id = Servlets.requiredId(request, "id");
            Optional<Project> project = projectDao.findById(id, user.getId());
            if (project.isEmpty()) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            String action = request.getParameter("action");
            if ("delete".equals(action)) {
                projectDao.delete(id, user.getId());
                LOG.info("Projet supprimé : id=" + id + " user=" + Logs.clean(user.getUsername()));
                response.sendRedirect(request.getContextPath() + "/projects");
            } else if ("update".equals(action)) {
                try {
                    update(request, id, user.getId());
                    response.sendRedirect(request.getContextPath() + "/project?id=" + id);
                } catch (ValidationException e) {
                    request.setAttribute("error", e.getMessage());
                    show(request, response, project.get(), HttpServletResponse.SC_BAD_REQUEST);
                }
            } else {
                throw new ValidationException("Action inconnue.");
            }
        } catch (ValidationException e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
        } catch (DataAccessException e) {
            throw new ServletException("Erreur technique pendant la modification d'un projet", e);
        }
    }

    private void update(HttpServletRequest request, long id, long ownerId)
            throws ValidationException, DataAccessException {
        String name = Validation.name(request.getParameter("name"));
        String description = Validation.description(request.getParameter("description"));
        ProjectStatus status = Validation.enumValue(ProjectStatus.class, request.getParameter("status"), "Statut");
        ProjectColor color = Validation.enumValue(ProjectColor.class, request.getParameter("color"), "Couleur");
        LocalDate start = Validation.optionalDate(request.getParameter("startDate"), "Début");
        LocalDate due = Validation.optionalDate(request.getParameter("dueDate"), "Fin prévue");
        Validation.dateOrder(start, due);
        projectDao.update(id, ownerId, name, description, status, color, start, due);
    }

    private void show(HttpServletRequest request, HttpServletResponse response, Project project, int status)
            throws ServletException, IOException {
        SessionUser user = Servlets.user(request);
        TaskFilter filter = new TaskFilter();
        filter.setProjectId(project.getId());
        try {
            request.setAttribute("tasks", taskDao.search(user.getId(), filter, Dates.today()));
        } catch (DataAccessException e) {
            throw new ServletException("Erreur technique pendant la lecture des tâches du projet", e);
        }
        request.setAttribute("project", project);
        request.setAttribute("colors", ProjectColor.values());
        request.setAttribute("projectStatuses", ProjectStatus.values());
        response.setStatus(status);
        Servlets.forward(request, response, "project");
    }
}
