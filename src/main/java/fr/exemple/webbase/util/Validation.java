package fr.exemple.webbase.util;

import fr.exemple.webbase.exception.ValidationException;

/**
 * Validation centralisée des saisies utilisateur.
 *
 * <p>Principe : on valide <em>côté serveur</em> (le HTML {@code maxlength} n'est
 * qu'un confort, un attaquant peut l'ignorer) et on renvoie la valeur nettoyée.
 * L'échappement HTML à l'affichage est fait séparément par {@code <c:out>}.</p>
 */
public final class Validation {

    public static final int TITLE_MAX = 100;
    public static final int CONTENT_MAX = 2000;

    private Validation() {
    }

    /** Valide et nettoie le titre d'une note (1 à 100 caractères, sans caractère de contrôle). */
    public static String noteTitle(String raw) throws ValidationException {
        String value = raw == null ? "" : raw.strip();
        if (value.isEmpty()) {
            throw new ValidationException("Le titre est obligatoire.");
        }
        if (value.length() > TITLE_MAX) {
            throw new ValidationException("Le titre ne doit pas dépasser " + TITLE_MAX + " caractères.");
        }
        if (hasControlChars(value, false)) {
            throw new ValidationException("Le titre contient des caractères non autorisés.");
        }
        return value;
    }

    /** Valide le contenu d'une note (0 à 2000 caractères, retours à la ligne autorisés). */
    public static String noteContent(String raw) throws ValidationException {
        String value = raw == null ? "" : raw.strip();
        if (value.length() > CONTENT_MAX) {
            throw new ValidationException("Le contenu ne doit pas dépasser " + CONTENT_MAX + " caractères.");
        }
        if (hasControlChars(value, true)) {
            throw new ValidationException("Le contenu contient des caractères non autorisés.");
        }
        return value;
    }

    /** Vrai si la chaîne contient un caractère de contrôle (hors \n, \r, \t si autorisés). */
    private static boolean hasControlChars(String value, boolean allowWhitespaceControls) {
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            boolean isAllowedWhitespace = c == '\n' || c == '\r' || c == '\t';
            if (Character.isISOControl(c) && !(allowWhitespaceControls && isAllowedWhitespace)) {
                return true;
            }
        }
        return false;
    }
}
