package fr.exemple.todoplan.util;

/**
 * Utilitaires de journalisation sécurisée.
 */
public final class Logs {

    private static final int MAX_LENGTH = 80;

    private Logs() {
        // Classe utilitaire : pas d'instance
    }

    /**
     * Neutralise une valeur fournie par l'utilisateur avant de l'écrire dans un journal.
     *
     * <p>Sans cela, un attaquant pourrait injecter des retours à la ligne pour
     * fabriquer de fausses lignes de log (« log injection »). Les caractères de
     * contrôle sont remplacés et la longueur est limitée.</p>
     */
    public static String clean(String value) {
        if (value == null) {
            return "null";
        }
        String cleaned = value.replaceAll("\\p{Cntrl}", "_");
        return cleaned.length() > MAX_LENGTH ? cleaned.substring(0, MAX_LENGTH) + "..." : cleaned;
    }
}
