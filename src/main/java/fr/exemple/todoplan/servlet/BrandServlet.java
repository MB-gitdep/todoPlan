package fr.exemple.todoplan.servlet;

import fr.exemple.todoplan.exception.DataAccessException;
import fr.exemple.todoplan.model.Asset;
import fr.exemple.todoplan.service.Settings;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Optional;

/**
 * Sert le logo ({@code /brand/logo}) et l'icône du site ({@code /brand/favicon}) téléversés par
 * l'administrateur. Public (visibles sur la page de connexion).
 *
 * <p>Seuls ces deux noms fixes sont acceptés (aucun chemin de fichier n'est jamais construit depuis
 * l'URL). Le type de contenu est celui détecté à l'envoi sur les octets de l'image.</p>
 */
@WebServlet(name = "BrandServlet", urlPatterns = "/brand/*")
public class BrandServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String name = request.getPathInfo() == null ? "" : request.getPathInfo().substring(1);
        if (!"logo".equals(name) && !"favicon".equals(name)) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        try {
            Optional<Asset> asset = Settings.asset(name);
            if (asset.isEmpty()) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            byte[] data = asset.get().getData();
            response.setContentType(asset.get().getContentType());
            response.setContentLength(data.length);
            response.getOutputStream().write(data);
        } catch (DataAccessException e) {
            throw new ServletException("Erreur technique pendant la lecture d'une image", e);
        }
    }
}
