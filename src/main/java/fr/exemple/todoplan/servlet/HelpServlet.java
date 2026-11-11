package fr.exemple.todoplan.servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/** Documentation d'utilisation de l'application (page statique, réservée aux utilisateurs connectés). */
@WebServlet(name = "HelpServlet", urlPatterns = "/help")
public class HelpServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Servlets.forward(request, response, "help");
    }
}
