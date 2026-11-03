package fr.exemple.todoplan.exception;

/**
 * Exception métier de base de l'application.
 *
 * <p>Toutes les exceptions "attendues" héritent de cette classe. Elles sont
 * volontairement <em>vérifiées</em> (checked) : le compilateur oblige chaque
 * appelant à décider quoi en faire (afficher un message, journaliser, propager).</p>
 */
public class AppException extends Exception {

    private static final long serialVersionUID = 1L;

    public AppException(String message) {
        super(message);
    }

    public AppException(String message, Throwable cause) {
        super(message, cause);
    }
}
