package fr.exemple.todoplan.servlet;

import fr.exemple.todoplan.util.Logs;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Gestionnaire central des erreurs (déclaré dans web.xml via {@code <error-page>}).
 *
 * <p>Il reçoit toutes les erreurs HTTP (403, 404...) et toutes les exceptions non
 * rattrapées. Règles :</p>
 * <ul>
 *   <li>le détail technique (exception, pile d'appels) va <strong>uniquement dans les journaux</strong> ;</li>
 *   <li>l'utilisateur voit un message neutre, et pour les erreurs serveur un
 *       <strong>numéro d'incident</strong> à communiquer à l'administrateur, qui retrouve
 *       la même référence dans les journaux ;</li>
 *   <li>la page n'est jamais affichée si on l'appelle directement (réponse 404).</li>
 * </ul>
 */
@WebServlet(name = "ErrorServlet", urlPatterns = "/error")
public class ErrorServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = Logger.getLogger(ErrorServlet.class.getName());

    /**
     * On surcharge service() (et non doGet/doPost) car la page d'erreur est appelée
     * avec la méthode HTTP de la requête d'origine, quelle qu'elle soit.
     */
    @Override
    protected void service(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Integer status = (Integer) request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        if (status == null) {
            // Appel direct de /error par un visiteur : on se comporte comme une page inexistante
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        Throwable cause = (Throwable) request.getAttribute(RequestDispatcher.ERROR_EXCEPTION);
        String uri = (String) request.getAttribute(RequestDispatcher.ERROR_REQUEST_URI);
        String incidentId = UUID.randomUUID().toString().substring(0, 8);

        if (status >= 500) {
            LOG.log(Level.SEVERE, "Incident " + incidentId + " : erreur " + status
                    + " sur " + Logs.clean(uri), cause);
            request.setAttribute("incidentId", incidentId);
        } else {
            LOG.warning("Erreur " + status + " sur " + Logs.clean(uri));
        }

        response.setStatus(status);
        request.setAttribute("errorStatus", status);
        request.setAttribute("errorTitle", titleFor(status));
        request.setAttribute("errorMessage", messageFor(status));
        request.getRequestDispatcher("/WEB-INF/jsp/error.jsp").forward(request, response);
    }

    private static String titleFor(int status) {
        return switch (status) {
            case 400 -> "Requête invalide";
            case 403 -> "Accès refusé";
            case 404 -> "Page introuvable";
            case 405 -> "Méthode non autorisée";
            case 429 -> "Trop de requêtes";
            default -> status >= 500 ? "Erreur interne" : "Requête refusée";
        };
    }

    private static String messageFor(int status) {
        return switch (status) {
            case 400 -> "La requête n'a pas pu être comprise.";
            case 403 -> "Vous n'avez pas le droit d'accéder à cette ressource, ou votre session a expiré. "
                    + "Rechargez la page puis réessayez.";
            case 404 -> "La page demandée n'existe pas.";
            case 405 -> "Cette action n'est pas autorisée sur cette page.";
            case 429 -> "Veuillez patienter avant de réessayer.";
            default -> status >= 500
                    ? "Une erreur interne est survenue. Si le problème persiste, communiquez le numéro "
                      + "d'incident ci-dessous à l'administrateur."
                    : "La requête a été refusée.";
        };
    }
}
