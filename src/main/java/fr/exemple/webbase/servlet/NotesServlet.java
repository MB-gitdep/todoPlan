package fr.exemple.webbase.servlet;

import fr.exemple.webbase.dao.NoteDao;
import fr.exemple.webbase.exception.DataAccessException;
import fr.exemple.webbase.exception.ValidationException;
import fr.exemple.webbase.model.SessionUser;
import fr.exemple.webbase.security.Sessions;
import fr.exemple.webbase.util.Logs;
import fr.exemple.webbase.util.Validation;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.logging.Logger;

/**
 * Gestion des notes personnelles de l'utilisateur connecté.
 *
 * <ul>
 *   <li>GET  /notes : liste ;</li>
 *   <li>POST /notes (action=create) : ajout ;</li>
 *   <li>POST /notes (action=delete) : suppression.</li>
 * </ul>
 *
 * <p>Après un POST réussi on redirige (motif « Post/Redirect/Get ») : un rafraîchissement
 * de la page ne rejoue pas l'ajout. L'accès est déjà réservé aux utilisateurs connectés
 * par {@code AuthFilter} ; le CSRF est vérifié par {@code CsrfFilter}.</p>
 */
@WebServlet(name = "NotesServlet", urlPatterns = "/notes")
public class NotesServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = Logger.getLogger(NotesServlet.class.getName());

    /** Plafond par utilisateur : évite qu'un compte remplisse la base. */
    private static final int MAX_NOTES_PER_USER = 200;
    private static final String VIEW = "/WEB-INF/jsp/notes.jsp";

    private final transient NoteDao noteDao = new NoteDao();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        show(request, response, HttpServletResponse.SC_OK);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        SessionUser user = Sessions.current(request);
        if (user == null) { // ceinture et bretelles : AuthFilter l'a déjà vérifié
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        try {
            String action = request.getParameter("action");
            if ("create".equals(action)) {
                createNote(request, user);
            } else if ("delete".equals(action)) {
                deleteNote(request, user);
            } else {
                throw new ValidationException("Action inconnue.");
            }
            response.sendRedirect(request.getContextPath() + "/notes");

        } catch (ValidationException e) {
            // Erreur de saisie : on réaffiche la page avec le message (sûr, destiné à l'utilisateur)
            request.setAttribute("error", e.getMessage());
            show(request, response, HttpServletResponse.SC_BAD_REQUEST);
        } catch (DataAccessException e) {
            throw new ServletException("Erreur technique pendant la gestion des notes", e);
        }
    }

    private void createNote(HttpServletRequest request, SessionUser user)
            throws ValidationException, DataAccessException {
        String title = Validation.noteTitle(request.getParameter("title"));
        String content = Validation.noteContent(request.getParameter("content"));
        if (noteDao.countByOwner(user.getId()) >= MAX_NOTES_PER_USER) {
            throw new ValidationException("Limite de " + MAX_NOTES_PER_USER + " notes atteinte.");
        }
        noteDao.create(user.getId(), title, content);
    }

    private void deleteNote(HttpServletRequest request, SessionUser user)
            throws ValidationException, DataAccessException {
        long noteId;
        try {
            noteId = Long.parseLong(request.getParameter("id"));
        } catch (NumberFormatException e) { // couvre aussi un paramètre absent (null)
            throw new ValidationException("Identifiant de note invalide.");
        }
        if (!noteDao.delete(noteId, user.getId())) {
            // Note inexistante OU appartenant à un autre : même réponse, on ne révèle rien
            LOG.warning("Suppression refusée : user=" + Logs.clean(user.getUsername()) + " note=" + noteId);
            throw new ValidationException("Note introuvable.");
        }
    }

    /** Charge les notes de l'utilisateur et affiche la page. */
    private void show(HttpServletRequest request, HttpServletResponse response, int status)
            throws ServletException, IOException {
        SessionUser user = Sessions.current(request);
        try {
            request.setAttribute("notes", noteDao.findByOwner(user.getId()));
        } catch (DataAccessException e) {
            throw new ServletException("Erreur technique pendant la lecture des notes", e);
        }
        response.setStatus(status);
        request.getRequestDispatcher(VIEW).forward(request, response);
    }
}
