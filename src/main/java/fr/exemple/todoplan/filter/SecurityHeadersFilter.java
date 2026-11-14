package fr.exemple.todoplan.filter;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * Ajoute les en-têtes HTTP de sécurité à toutes les réponses (y compris les pages d'erreur).
 *
 * <p>Premier filtre de la chaîne (voir web.xml) : il fixe aussi l'encodage UTF-8 des
 * requêtes avant que quiconque ne lise un paramètre.</p>
 */
public class SecurityHeadersFilter implements Filter {

    /**
     * Politique de contenu : tout est interdit sauf les ressources de notre propre origine.
     * Pas de script ni de style « inline » : même si un attaquant réussissait une injection
     * HTML (XSS), le navigateur refuserait d'exécuter son script.
     */
    private static final String CSP = "default-src 'none'; "
            + "script-src 'self'; style-src 'self'; img-src 'self' data:; connect-src 'self'; "
            + "form-action 'self'; base-uri 'none'; frame-ancestors 'none'";

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;

        request.setCharacterEncoding("UTF-8");

        response.setHeader("Content-Security-Policy", CSP);
        response.setHeader("X-Content-Type-Options", "nosniff");          // pas de devinette de type MIME
        response.setHeader("X-Frame-Options", "DENY");                    // anti-clickjacking (anciens navigateurs)
        response.setHeader("Referrer-Policy", "no-referrer");             // ne divulgue pas les URL
        response.setHeader("Permissions-Policy", "camera=(), microphone=(), geolocation=()");
        response.setHeader("Cross-Origin-Opener-Policy", "same-origin");
        response.setHeader("Cross-Origin-Resource-Policy", "same-origin"); // nos ressources ne servent qu'à ce site

        // HSTS n'a de sens qu'en HTTPS (request.isSecure() est vrai derrière un proxy
        // correctement configuré avec RemoteIpValve, voir README).
        if (request.isSecure()) {
            response.setHeader("Strict-Transport-Security", "max-age=31536000; includeSubDomains");
        }

        // Fichiers statiques, thème généré et images de marque : cache autorisé (leurs URL portent un ?v=)
        String path = request.getServletPath();
        if (path.startsWith("/static/") || "/theme.css".equals(path) || path.startsWith("/brand")) {
            response.setHeader("Cache-Control", "public, max-age=3600");
        } else {
            // Pages dynamiques : jamais mises en cache (elles contiennent des données personnelles)
            response.setHeader("Cache-Control", "no-store");
            response.setHeader("Pragma", "no-cache");
        }

        chain.doFilter(req, res);
    }
}
