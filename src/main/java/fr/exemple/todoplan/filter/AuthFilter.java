package fr.exemple.todoplan.filter;

import fr.exemple.todoplan.dao.UserDao;
import fr.exemple.todoplan.exception.DataAccessException;
import fr.exemple.todoplan.model.SessionUser;
import fr.exemple.todoplan.model.User;
import fr.exemple.todoplan.security.Sessions;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * Contrôle d'accès : réserve les URL protégées (voir web.xml) aux utilisateurs connectés,
 * et la zone {@code /admin/*} aux administrateurs.
 *
 * <p>Principe « refus par défaut » : seules les pages explicitement publiques
 * (/login, /health, /static/*) sont accessibles sans connexion.</p>
 */
public class AuthFilter implements Filter {

    /** Le compte est revérifié en base au plus toutes les 60 secondes (et non à chaque requête). */
    private static final long REVALIDATE_MS = 60_000;

    private static final Logger LOG = Logger.getLogger(AuthFilter.class.getName());

    private final UserDao userDao = new UserDao();

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;

        SessionUser user = Sessions.current(request);
        if (user == null) {
            // Redirection fixe vers /login : on ne reprend jamais une URL fournie par le client
            // (évite la faille de « redirection ouverte »).
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }

        // Un compte désactivé ou rétrogradé depuis la création de la session perd immédiatement ses droits
        // (au plus 60 s plus tard), sans attendre l'expiration de la session.
        HttpSession session = request.getSession(false);
        Long checkedAt = session == null ? null : (Long) session.getAttribute(Sessions.CHECKED_ATTR);
        long now = System.currentTimeMillis();
        if (session != null && (checkedAt == null || now - checkedAt > REVALIDATE_MS)) {
            try {
                Optional<User> fresh = userDao.findById(user.getId());
                if (fresh.isEmpty() || !fresh.get().isEnabled()) {
                    LOG.info("Session fermée : compte désactivé ou supprimé (id=" + user.getId() + ")");
                    Sessions.logout(request);
                    response.sendRedirect(request.getContextPath() + "/login");
                    return;
                }
                user = SessionUser.from(fresh.get());          // rôle éventuellement modifié
                session.setAttribute(Sessions.USER_ATTR, user);
                session.setAttribute(Sessions.CHECKED_ATTR, now);
                request.setAttribute("currentUser", user);
            } catch (DataAccessException e) {
                throw new ServletException("Erreur technique pendant la vérification du compte", e);
            }
        }

        if (request.getServletPath().startsWith("/admin") && !user.isAdmin()) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        chain.doFilter(req, res);
    }
}
