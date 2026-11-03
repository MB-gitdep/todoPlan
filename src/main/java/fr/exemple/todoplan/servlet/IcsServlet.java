package fr.exemple.todoplan.servlet;

import fr.exemple.todoplan.dao.AgendaDao;
import fr.exemple.todoplan.exception.DataAccessException;
import fr.exemple.todoplan.model.SessionUser;
import fr.exemple.todoplan.service.IcsWriter;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Export de l'agenda de l'utilisateur au format iCalendar ({@code /agenda.ics}), à importer dans
 * un autre agenda. Réservé aux utilisateurs connectés : on ne télécharge que ses propres événements.
 */
@WebServlet(name = "IcsServlet", urlPatterns = "/agenda.ics")
public class IcsServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final transient AgendaDao agendaDao = new AgendaDao();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        SessionUser user = Servlets.user(request);
        String content;
        try {
            content = IcsWriter.write(agendaDao.findEvents(user.getId(), LocalDate.of(2000, 1, 1),
                    LocalDate.of(2100, 12, 31), null), Instant.now());
        } catch (DataAccessException e) {
            throw new ServletException("Erreur technique pendant l'export de l'agenda", e);
        }
        byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
        response.setContentType("text/calendar; charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=\"todoplan.ics\"");
        response.setContentLength(bytes.length);
        response.getOutputStream().write(bytes);
    }
}
