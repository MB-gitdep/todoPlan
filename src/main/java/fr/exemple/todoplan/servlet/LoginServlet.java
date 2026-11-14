package fr.exemple.todoplan.servlet;

import fr.exemple.todoplan.dao.UserDao;
import fr.exemple.todoplan.exception.DataAccessException;
import fr.exemple.todoplan.model.AppSettings;
import fr.exemple.todoplan.model.SessionUser;
import fr.exemple.todoplan.model.User;
import fr.exemple.todoplan.security.LoginAttemptTracker;
import fr.exemple.todoplan.security.PasswordHasher;
import fr.exemple.todoplan.security.Sessions;
import fr.exemple.todoplan.service.Settings;
import fr.exemple.todoplan.util.Logs;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Duration;
import java.util.Locale;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * Connexion des utilisateurs (GET : formulaire, POST : vérification).
 *
 * <p>Mesures de sécurité appliquées ici :</p>
 * <ul>
 *   <li>message d'erreur identique que l'identifiant n'existe pas ou que le mot de passe soit faux ;</li>
 *   <li>temps de calcul équivalent dans les deux cas (empreinte factice) ;</li>
 *   <li>blocage temporaire après 5 échecs (force brute) ;</li>
 *   <li>nouvel identifiant de session et nouveau jeton CSRF à la connexion ;</li>
 *   <li>longueur maximale du mot de passe (évite d'imposer un calcul de hachage énorme) ;</li>
 *   <li>redirection fixe après connexion (pas de redirection ouverte).</li>
 * </ul>
 */
@WebServlet(name = "LoginServlet", urlPatterns = "/login")
public class LoginServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = Logger.getLogger(LoginServlet.class.getName());

    private static final int IP_FACTOR = 4;
    private static final int USERNAME_FACTOR = 10;
    private static final int MAX_USERNAME_LENGTH = 50;
    private static final int MAX_PASSWORD_LENGTH = 128;
    private static final String LOGIN_VIEW = "/WEB-INF/jsp/login.jsp";
    private static final String GENERIC_ERROR = "Identifiant ou mot de passe incorrect.";

    /** Échecs comptés par couple (IP, identifiant) ; seuils par défaut 5 / 15 min, ensuite réglables. */
    private static final LoginAttemptTracker TRACKER = new LoginAttemptTracker(5, Duration.ofMinutes(15));

    // Les servlets sont partagées entre threads : ce champ est final et sans état, donc sûr.
    private final transient UserDao userDao = new UserDao();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (Sessions.current(request) != null) {
            response.sendRedirect(request.getContextPath() + "/dashboard");
            return;
        }
        request.getRequestDispatcher(LOGIN_VIEW).forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // Identifiant insensible à la casse : stocké et comparé en minuscules
        String username = request.getParameter("username") == null
                ? "" : request.getParameter("username").strip().toLowerCase(Locale.ROOT);
        String password = request.getParameter("password");

        if (username.isEmpty() || username.length() > MAX_USERNAME_LENGTH
                || password == null || password.isEmpty() || password.length() > MAX_PASSWORD_LENGTH) {
            showError(request, response, HttpServletResponse.SC_BAD_REQUEST,
                    "Veuillez saisir un identifiant et un mot de passe valides.");
            return;
        }

        // Seuils de blocage réglables (Paramètres > Sécurité)
        AppSettings settings = Settings.current();
        TRACKER.configure(settings.getMaxAttempts(), Duration.ofMinutes(settings.getLockMinutes()));

        // Trois compteurs d'échecs : (adresse + identifiant) au seuil réglé ; toute l'adresse à 4x ce seuil
        // (change d'identifiant à chaque série d'essais) ; tout l'identifiant, d'où qu'on vienne, à 10x
        // (essais répartis sur plusieurs adresses). Seuils larges pour qu'un tiers ne puisse pas
        // verrouiller facilement le compte de quelqu'un d'autre.
        String ip = request.getRemoteAddr();
        String attemptKey = ip + "|" + username;
        String ipKey = ip + "|*";
        String userKey = "*|" + username;
        int maxAttempts = settings.getMaxAttempts();
        if (TRACKER.isBlocked(attemptKey, maxAttempts)
                || TRACKER.isBlocked(ipKey, maxAttempts * IP_FACTOR)
                || TRACKER.isBlocked(userKey, maxAttempts * USERNAME_FACTOR)) {
            LOG.warning("Connexion bloquée (trop d'échecs) : user=" + Logs.clean(username)
                    + " ip=" + Logs.clean(request.getRemoteAddr()));
            showError(request, response, 429, "Trop de tentatives. Réessayez dans quelques minutes.");
            return;
        }

        try {
            Optional<User> found = userDao.findByUsername(username);
            boolean authenticated;
            if (found.isPresent()) {
                User user = found.get();
                authenticated = PasswordHasher.verify(password.toCharArray(), user.getPasswordHash())
                        && user.isEnabled();
            } else {
                // Compte inconnu : on fait quand même un calcul de hachage (voir DUMMY_HASH)
                PasswordHasher.verify(password.toCharArray(), PasswordHasher.DUMMY_HASH);
                authenticated = false;
            }

            if (!authenticated) {
                TRACKER.recordFailure(attemptKey);
                TRACKER.recordFailure(ipKey);
                TRACKER.recordFailure(userKey);
                LOG.warning("Échec de connexion : user=" + Logs.clean(username)
                        + " ip=" + Logs.clean(request.getRemoteAddr()));
                showError(request, response, HttpServletResponse.SC_UNAUTHORIZED, GENERIC_ERROR);
                return;
            }

            TRACKER.reset(attemptKey);
            Sessions.login(request, SessionUser.from(found.get()));
            LOG.info("Connexion réussie : user=" + Logs.clean(username));
            response.sendRedirect(request.getContextPath() + "/dashboard");

        } catch (DataAccessException e) {
            // Erreur technique : on la remonte, ErrorServlet affichera une page neutre + n° d'incident
            throw new ServletException("Erreur technique pendant l'authentification", e);
        }
    }

    /** Réaffiche le formulaire avec un message et le code HTTP adapté. */
    private void showError(HttpServletRequest request, HttpServletResponse response, int status, String message)
            throws ServletException, IOException {
        request.setAttribute("error", message);
        response.setStatus(status);
        request.getRequestDispatcher(LOGIN_VIEW).forward(request, response);
    }
}
