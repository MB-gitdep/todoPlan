package fr.exemple.todoplan.servlet;

import fr.exemple.todoplan.dao.ProjectDao;
import fr.exemple.todoplan.dao.TaskDao;
import fr.exemple.todoplan.exception.DataAccessException;
import fr.exemple.todoplan.model.Project;
import fr.exemple.todoplan.model.ProjectStatus;
import fr.exemple.todoplan.model.SessionUser;
import fr.exemple.todoplan.model.TaskFilter;
import fr.exemple.todoplan.service.Settings;
import fr.exemple.todoplan.util.Dates;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

/**
 * Tableau de bord : compteurs, tâches en retard, échéances des 14 prochains jours, projets en cours.
 */
@WebServlet(name = "DashboardServlet", urlPatterns = "/dashboard")
public class DashboardServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final int LIST_LIMIT = 10;

    private final transient TaskDao taskDao = new TaskDao();
    private final transient ProjectDao projectDao = new ProjectDao();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        SessionUser user = Servlets.user(request);
        LocalDate today = Dates.today();
        int upcomingDays = Settings.current().getDueSoonDays();
        try {
            request.setAttribute("stats", taskDao.stats(user.getId(), today));

            TaskFilter late = new TaskFilter();
            late.setOverdueOnly(true);
            late.setLimit(LIST_LIMIT);
            request.setAttribute("lateTasks", taskDao.search(user.getId(), late, today));

            TaskFilter upcoming = new TaskFilter();
            upcoming.setHideDone(true);
            upcoming.setDueFrom(today);
            upcoming.setDueTo(today.plusDays(upcomingDays));
            upcoming.setLimit(LIST_LIMIT);
            request.setAttribute("upcomingTasks", taskDao.search(user.getId(), upcoming, today));

            List<Project> running = projectDao.findByOwner(user.getId()).stream()
                    .filter(p -> p.getStatus() == ProjectStatus.ACTIVE || p.getStatus() == ProjectStatus.ON_HOLD)
                    .toList();
            request.setAttribute("projects", running);
        } catch (DataAccessException e) {
            throw new ServletException("Erreur technique pendant l'affichage du tableau de bord", e);
        }
        request.setAttribute("upcomingDays", upcomingDays);
        Servlets.forward(request, response, "dashboard");
    }
}
