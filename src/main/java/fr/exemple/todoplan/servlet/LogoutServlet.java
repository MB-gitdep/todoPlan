package fr.exemple.todoplan.servlet;

import fr.exemple.todoplan.security.Sessions;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * Déconnexion. Uniquement en POST (protégé par le jeton CSRF) : un simple lien ou une
 * image piégée sur un autre site ne peut donc pas déconnecter l'utilisateur.
 */
@WebServlet(name = "LogoutServlet", urlPatterns = "/logout")
public class LogoutServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Sessions.logout(request);
        response.sendRedirect(request.getContextPath() + "/login");
    }
}
