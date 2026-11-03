package fr.exemple.todoplan.exception;

/**
 * Erreur d'accès aux données (connexion impossible, requête SQL en échec...).
 *
 * <p><strong>Le message est technique</strong> : il est écrit dans les journaux
 * mais n'est jamais montré à l'utilisateur (voir {@code ErrorServlet}).</p>
 */
public class DataAccessException extends AppException {

    private static final long serialVersionUID = 1L;

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
