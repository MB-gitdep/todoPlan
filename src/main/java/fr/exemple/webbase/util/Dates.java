package fr.exemple.webbase.util;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Formatage des dates pour l'affichage.
 */
public final class Dates {

    private static final DateTimeFormatter DISPLAY =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.of("Europe/Paris"));

    private Dates() {
    }

    /** Formate un instant au format français (fuseau Europe/Paris). */
    public static String format(Instant instant) {
        return instant == null ? "" : DISPLAY.format(instant);
    }
}
