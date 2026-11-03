package fr.exemple.todoplan.servlet;

import fr.exemple.todoplan.dao.UserDao;
import fr.exemple.todoplan.exception.DataAccessException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * Liste des comptes (lecture seule), réservée aux administrateurs.
 * Le contrôle du rôle ADMIN est fait par {@code AuthFilter} (zone /admin/*).
 */
@WebServlet(name = "AdminUsersServlet", urlPatterns = "/admin/users")
public class AdminUsersServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final transient UserDao userDao = new UserDao();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            request.setAttribute("users", userDao.findAll());
        } catch (DataAccessException e) {
            throw new ServletException("Erreur technique pendant la lecture des utilisateurs", e);
        }
        request.getRequestDispatcher("/WEB-INF/jsp/admin-users.jsp").forward(request, response);
    }
}
