package fr.exemple.todoplan.exception;

/**
 * Donnée saisie invalide (champ vide, trop long, caractères interdits...).
 *
 * <p><strong>Le message est destiné à l'utilisateur</strong> et s'affiche tel quel
 * dans la page : il ne doit donc jamais contenir d'information technique.</p>
 */
public class ValidationException extends AppException {

    private static final long serialVersionUID = 1L;

    public ValidationException(String userMessage) {
        super(userMessage);
    }
}
