package fr.exemple.todoplan.servlet;

import fr.exemple.todoplan.exception.ValidationException;
import fr.exemple.todoplan.model.SessionUser;
import fr.exemple.todoplan.security.Sessions;
import fr.exemple.todoplan.util.Validation;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * Outils communs aux servlets : affichage d'une vue, lecture sûre des paramètres.
 */
final class Servlets {

    private Servlets() {
    }

    /** Transmet la requête à une JSP (rangées sous /WEB-INF : jamais accessibles directement). */
    static void forward(HttpServletRequest request, HttpServletResponse response, String view)
            throws ServletException, IOException {
        request.getRequestDispatcher("/WEB-INF/jsp/" + view + ".jsp").forward(request, response);
    }

    /** Utilisateur connecté (garanti non nul pour les URL protégées par AuthFilter). */
    static SessionUser user(HttpServletRequest request) {
        SessionUser user = Sessions.current(request);
        if (user == null) {
            throw new IllegalStateException("Utilisateur absent d'une URL protégée");
        }
        return user;
    }

    /** Identifiant numérique obligatoire ; {@link ValidationException} si absent ou invalide. */
    static long requiredId(HttpServletRequest request, String name) throws ValidationException {
        return Validation.id(request.getParameter(name));
    }

    /** Identifiant numérique facultatif : {@code null} si absent ou invalide (filtres d'URL tolérants). */
    static Long optionalId(HttpServletRequest request, String name) {
        String raw = request.getParameter(name);
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Validation.id(raw);
        } catch (ValidationException e) {
            return null;
        }
    }

    /** Valeur d'énumération facultative issue d'un filtre d'URL : {@code null} si absente ou inconnue. */
    static <E extends Enum<E>> E optionalEnum(HttpServletRequest request, String name, Class<E> type) {
        String raw = request.getParameter(name);
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Enum.valueOf(type, raw.strip());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
