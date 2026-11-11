package fr.exemple.todoplan.filter;

import fr.exemple.todoplan.service.Settings;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import java.io.IOException;

/**
 * Met les réglages de l'application à disposition des pages sous le nom {@code app}
 * ({@code ${app.name}}, {@code ${app.helpIcons}}...).
 *
 * <p>Premier filtre de la chaîne, appliqué aussi aux pages d'erreur : le nom et le thème du site
 * s'affichent même quand une erreur survient.</p>
 */
public class SettingsFilter implements Filter {

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        req.setAttribute("app", Settings.current());
        chain.doFilter(req, res);
    }
}
