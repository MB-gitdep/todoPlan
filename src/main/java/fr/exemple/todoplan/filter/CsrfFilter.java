package fr.exemple.todoplan.filter;

import fr.exemple.todoplan.security.CsrfTokens;
import fr.exemple.todoplan.security.Sessions;
import fr.exemple.todoplan.util.Logs;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Protection CSRF et préparation du contexte des pages.
 *
 * <ol>
 *   <li>Toute requête « non sûre » (POST, PUT, DELETE...) doit porter le bon jeton
 *       anti-CSRF, sinon elle est refusée (403).</li>
 *   <li>Pour les JSP, expose deux attributs de requête : {@code csrfToken} et
 *       {@code currentUser} (les pages sont en {@code session="false"} et ne touchent
 *       donc jamais directement à la session).</li>
 * </ol>
 *
 * <p>Une session n'est créée que sur la page de connexion : les visiteurs anonymes
 * qui consultent autre chose (ou /health) ne consomment pas de mémoire serveur.</p>
 */
public class CsrfFilter implements Filter {

    private static final Logger LOG = Logger.getLogger(CsrfFilter.class.getName());
    /** Durée de vie d'une session non connectée : 10 minutes, largement de quoi saisir son mot de passe. */
    private static final int PRE_LOGIN_TIMEOUT_SECONDS = 600;
    private static final Set<String> SAFE_METHODS = Set.of("GET", "HEAD", "OPTIONS");

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;
        String path = request.getServletPath();

        // Les fichiers statiques n'ont besoin ni de session ni de jeton
        if (path.startsWith("/static/")) {
            chain.doFilter(req, res);
            return;
        }

        HttpSession session = request.getSession(false);

        if (!SAFE_METHODS.contains(request.getMethod())) {
            String submitted = request.getParameter(CsrfTokens.PARAM);
            if (!CsrfTokens.isValid(session, submitted)) {
                LOG.warning("Jeton CSRF invalide ou absent : " + Logs.clean(request.getMethod())
                        + " " + Logs.clean(path) + " depuis " + Logs.clean(request.getRemoteAddr()));
                response.sendError(HttpServletResponse.SC_FORBIDDEN);
                return;
            }
        }

        // Le formulaire de connexion a besoin d'un jeton : on crée la session à cet endroit seulement
        if (session == null && "/login".equals(path)) {
            session = request.getSession(true);
            // Session anonyme (juste le jeton du formulaire) : durée courte pour qu'on ne puisse pas
            // en accumuler en mémoire ; la vraie durée est appliquée à la connexion (Sessions.login).
            session.setMaxInactiveInterval(PRE_LOGIN_TIMEOUT_SECONDS);
        }
        if (session != null) {
            request.setAttribute("csrfToken", CsrfTokens.getOrCreate(session));
            request.setAttribute("currentUser", session.getAttribute(Sessions.USER_ATTR));
        }

        chain.doFilter(req, res);
    }
}
