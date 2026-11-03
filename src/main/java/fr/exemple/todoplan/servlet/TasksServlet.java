package fr.exemple.todoplan.servlet;

import fr.exemple.todoplan.dao.ProjectDao;
import fr.exemple.todoplan.dao.TaskDao;
import fr.exemple.todoplan.exception.DataAccessException;
import fr.exemple.todoplan.model.SessionUser;
import fr.exemple.todoplan.model.TaskFilter;
import fr.exemple.todoplan.model.TaskPriority;
import fr.exemple.todoplan.model.TaskStatus;
import fr.exemple.todoplan.util.Dates;
import fr.exemple.todoplan.util.Validation;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * Liste des tâches avec filtres (projet, statut, priorité, texte, retard) et tri.
 *
 * <p>Les filtres viennent de l'URL (GET) : ils sont lus de façon <em>tolérante</em> (une valeur
 * inconnue est simplement ignorée) et ne servent jamais à construire du SQL directement.</p>
 */
@WebServlet(name = "TasksServlet", urlPatterns = "/tasks")
public class TasksServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final transient TaskDao taskDao = new TaskDao();
    private final transient ProjectDao projectDao = new ProjectDao();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        SessionUser user = Servlets.user(request);

        TaskFilter filter = new TaskFilter();
        String project = request.getParameter("project");
        if ("none".equals(project)) {
            filter.setWithoutProject(true);
        } else {
            filter.setProjectId(Servlets.optionalId(request, "project"));
        }
        filter.setStatus(Servlets.optionalEnum(request, "status", TaskStatus.class));
        filter.setPriority(Servlets.optionalEnum(request, "priority", TaskPriority.class));
        filter.setQuery(Validation.searchText(request.getParameter("q")));
        filter.setOverdueOnly("1".equals(request.getParameter("late")));
        filter.setHideDone("1".equals(request.getParameter("hidedone")));
        filter.setSort(Servlets.optionalEnum(request, "sort", TaskFilter.Sort.class));

        try {
            request.setAttribute("tasks", taskDao.search(user.getId(), filter, Dates.today()));
            request.setAttribute("projects", projectDao.findByOwner(user.getId()));
        } catch (DataAccessException e) {
            throw new ServletException("Erreur technique pendant la recherche de tâches", e);
        }
        request.setAttribute("filter", filter);
        request.setAttribute("projectParam", project == null ? "" : project);
        request.setAttribute("statuses", TaskStatus.values());
        request.setAttribute("priorities", TaskPriority.values());
        request.setAttribute("sorts", TaskFilter.Sort.values());
        Servlets.forward(request, response, "tasks");
    }
}
