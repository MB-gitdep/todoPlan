package fr.exemple.todoplan.filter;

import fr.exemple.todoplan.model.SessionUser;
import fr.exemple.todoplan.security.Sessions;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * Contrôle d'accès : réserve les URL protégées (voir web.xml) aux utilisateurs connectés,
 * et la zone {@code /admin/*} aux administrateurs.
 *
 * <p>Principe « refus par défaut » : seules les pages explicitement publiques
 * (/login, /health, /static/*) sont accessibles sans connexion.</p>
 */
public class AuthFilter implements Filter {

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
        if (request.getServletPath().startsWith("/admin") && !user.isAdmin()) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        chain.doFilter(req, res);
    }
}
