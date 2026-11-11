package fr.exemple.todoplan.servlet;

import fr.exemple.todoplan.service.ChangelogParser;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Journal des modifications affiché dans l'application.
 *
 * <p>La source est le fichier {@code CHANGELOG.md} du projet, embarqué dans le WAR à la compilation :
 * il n'y a donc qu'UN seul journal à tenir à jour. Lu et analysé une seule fois (il ne change pas
 * pendant l'exécution).</p>
 */
@WebServlet(name = "ChangelogServlet", urlPatterns = "/changelog")
public class ChangelogServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = Logger.getLogger(ChangelogServlet.class.getName());

    private static volatile List<ChangelogParser.Release> cache;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setAttribute("releases", releases());
        Servlets.forward(request, response, "changelog");
    }

    private static List<ChangelogParser.Release> releases() {
        List<ChangelogParser.Release> releases = cache;
        if (releases == null) {
            try (InputStream in = ChangelogServlet.class.getResourceAsStream("/CHANGELOG.md")) {
                releases = in == null ? List.of()
                        : ChangelogParser.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            } catch (IOException e) {
                LOG.log(Level.WARNING, "Lecture de CHANGELOG.md impossible", e);
                releases = List.of();
            }
            cache = releases;
        }
        return releases;
    }
}
