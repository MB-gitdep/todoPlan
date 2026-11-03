package fr.exemple.todoplan.util;

import fr.exemple.todoplan.exception.ValidationException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * Validation centralisée des saisies utilisateur.
 *
 * <p>Principe : on valide <em>côté serveur</em> (les attributs HTML {@code maxlength}, {@code required}
 * ou {@code type="date"} ne sont qu'un confort, un attaquant peut les ignorer) et on renvoie la valeur
 * nettoyée. L'échappement HTML à l'affichage est fait séparément par {@code <c:out>}.</p>
 *
 * <p>Les messages des {@link ValidationException} sont destinés à l'utilisateur : clairs, sans détail technique.</p>
 */
public final class Validation {

    public static final int TITLE_MAX = 100;
    public static final int DESCRIPTION_MAX = 2000;
    public static final int SEARCH_MAX = 100;
    public static final int MAX_HOURS = 10_000;
    private static final int MIN_YEAR = 2000;
    private static final int MAX_YEAR = 2100;

    private Validation() {
    }

    /** Titre d'une tâche ou d'une étape (1 à 100 caractères, sans caractère de contrôle). */
    public static String title(String raw) throws ValidationException {
        return requiredText(raw, "Le titre", TITLE_MAX);
    }

    /** Nom d'un projet (1 à 100 caractères, sans caractère de contrôle). */
    public static String name(String raw) throws ValidationException {
        return requiredText(raw, "Le nom", TITLE_MAX);
    }

    /** Description (0 à 2000 caractères, retours à la ligne autorisés). */
    public static String description(String raw) throws ValidationException {
        String value = raw == null ? "" : raw.strip();
        if (value.length() > DESCRIPTION_MAX) {
            throw new ValidationException("La description ne doit pas dépasser " + DESCRIPTION_MAX + " caractères.");
        }
        if (hasControlChars(value, true)) {
            throw new ValidationException("La description contient des caractères non autorisés.");
        }
        return value;
    }

    /**
     * Date facultative au format ISO (aaaa-mm-jj, celui des champs {@code <input type="date">}).
     *
     * @return la date, ou {@code null} si le champ est vide
     */
    public static LocalDate optionalDate(String raw, String label) throws ValidationException {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            LocalDate date = LocalDate.parse(raw.strip());
            if (date.getYear() < MIN_YEAR || date.getYear() > MAX_YEAR) {
                throw new ValidationException("La date « " + label + " » doit être comprise entre "
                        + MIN_YEAR + " et " + MAX_YEAR + ".");
            }
            return date;
        } catch (DateTimeParseException e) {
            throw new ValidationException("La date « " + label + " » est invalide.");
        }
    }

    /** Vérifie la cohérence début / fin prévue (la fin ne peut pas précéder le début). */
    public static void dateOrder(LocalDate start, LocalDate due) throws ValidationException {
        if (start != null && due != null && due.isBefore(start)) {
            throw new ValidationException("La fin prévue ne peut pas être antérieure au début.");
        }
    }

    /** Estimation en heures, facultative (entier de 0 à 10 000). */
    public static Integer optionalHours(String raw) throws ValidationException {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            int hours = Integer.parseInt(raw.strip());
            if (hours < 0 || hours > MAX_HOURS) {
                throw new ValidationException("L'estimation doit être comprise entre 0 et " + MAX_HOURS + " heures.");
            }
            return hours;
        } catch (NumberFormatException e) {
            throw new ValidationException("L'estimation doit être un nombre entier d'heures.");
        }
    }

    /** Convertit une saisie en valeur d'énumération (liste fermée) ; refuse toute autre valeur. */
    public static <E extends Enum<E>> E enumValue(Class<E> type, String raw, String label)
            throws ValidationException {
        if (raw != null) {
            try {
                return Enum.valueOf(type, raw.strip());
            } catch (IllegalArgumentException e) {
                // tombe dans le message ci-dessous
            }
        }
        throw new ValidationException("La valeur choisie pour « " + label + " » est invalide.");
    }

    /** Identifiant numérique strictement positif. */
    public static long id(String raw) throws ValidationException {
        try {
            long id = Long.parseLong(raw == null ? "" : raw.strip());
            if (id > 0) {
                return id;
            }
        } catch (NumberFormatException e) {
            // tombe dans le message ci-dessous
        }
        throw new ValidationException("Identifiant invalide.");
    }

    /** Texte de recherche : tronqué, sans caractère de contrôle, jamais {@code null}. */
    public static String searchText(String raw) {
        if (raw == null) {
            return "";
        }
        String cleaned = raw.strip().replaceAll("\\p{Cntrl}", " ");
        return cleaned.length() > SEARCH_MAX ? cleaned.substring(0, SEARCH_MAX) : cleaned;
    }

    private static String requiredText(String raw, String label, int max) throws ValidationException {
        String value = raw == null ? "" : raw.strip();
        if (value.isEmpty()) {
            throw new ValidationException(label + " est obligatoire.");
        }
        if (value.length() > max) {
            throw new ValidationException(label + " ne doit pas dépasser " + max + " caractères.");
        }
        if (hasControlChars(value, false)) {
            throw new ValidationException(label + " contient des caractères non autorisés.");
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
