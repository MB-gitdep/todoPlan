package fr.exemple.todoplan.servlet;

import fr.exemple.todoplan.dao.AgendaDao;
import fr.exemple.todoplan.dao.ProjectDao;
import fr.exemple.todoplan.exception.DataAccessException;
import fr.exemple.todoplan.model.AgendaEvent;
import fr.exemple.todoplan.model.SessionUser;
import fr.exemple.todoplan.service.AgendaBuilder;
import fr.exemple.todoplan.service.Settings;
import fr.exemple.todoplan.util.Dates;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * Agenda en vue mensuelle ou hebdomadaire : débuts, fins prévues de tâches et échéances d'étapes.
 *
 * <p>Paramètres d'URL (tous facultatifs, lus de façon tolérante) : {@code view=month|week},
 * {@code date=aaaa-mm-jj}, {@code project=<id>}. Une date illisible ramène simplement à aujourd'hui.</p>
 */
@WebServlet(name = "AgendaServlet", urlPatterns = "/agenda")
public class AgendaServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final transient AgendaDao agendaDao = new AgendaDao();
    private final transient ProjectDao projectDao = new ProjectDao();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        SessionUser user = Servlets.user(request);
        LocalDate today = Dates.today();

        // Sans paramètre « view », on prend la vue par défaut réglée par l'administrateur
        String viewParam = request.getParameter("view");
        AgendaBuilder.ViewType type = AgendaBuilder.ViewType.fromParam(
                viewParam == null ? Settings.current().getAgendaView() : viewParam);
        LocalDate anchor = parseDate(request.getParameter("date"), today);
        Long projectId = Servlets.optionalId(request, "project");

        AgendaBuilder.Range range = AgendaBuilder.range(type, anchor);
        try {
            List<AgendaEvent> events = agendaDao.findEvents(user.getId(), range.from(), range.to(), projectId);
            request.setAttribute("agenda", AgendaBuilder.build(type, anchor, today, events));
            request.setAttribute("projects", projectDao.findByOwner(user.getId()));
        } catch (DataAccessException e) {
            throw new ServletException("Erreur technique pendant la lecture de l'agenda", e);
        }
        request.setAttribute("viewTypes", AgendaBuilder.ViewType.values());
        request.setAttribute("projectId", projectId);
        request.setAttribute("today", today);
        Servlets.forward(request, response, "agenda");
    }

    /** Date ISO tolérante : en cas de valeur absente, illisible ou hors bornes, on prend {@code fallback}. */
    private static LocalDate parseDate(String raw, LocalDate fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        try {
            LocalDate date = LocalDate.parse(raw.strip());
            return date.getYear() < 2000 || date.getYear() > 2100 ? fallback : date;
        } catch (DateTimeParseException e) {
            return fallback;
        }
    }
}
