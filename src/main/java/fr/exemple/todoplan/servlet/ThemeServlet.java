package fr.exemple.todoplan.servlet;

import fr.exemple.todoplan.service.Settings;
import fr.exemple.todoplan.service.ThemeCss;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Feuille de style du thème ({@code /theme.css}), générée depuis les réglages.
 * Publique (la page de connexion en a besoin) ; l'URL porte la version des réglages
 * ({@code ?v=...}) pour que le navigateur la recharge dès qu'un réglage change.
 */
@WebServlet(name = "ThemeServlet", urlPatterns = "/theme.css")
public class ThemeServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        byte[] css = ThemeCss.build(Settings.current()).getBytes(StandardCharsets.UTF_8);
        response.setContentType("text/css; charset=UTF-8");
        response.setContentLength(css.length);
        response.getOutputStream().write(css);
    }
}
