package fr.exemple.todoplan.util;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Dates : fuseau de référence de l'application et formatage pour l'affichage.
 */
public final class Dates {

    /** Fuseau de référence : « aujourd'hui » est toujours calculé en heure de Paris, quel que soit le serveur. */
    public static final ZoneId ZONE = ZoneId.of("Europe/Paris");

    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZONE);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private Dates() {
    }

    /** Date du jour (Europe/Paris). */
    public static LocalDate today() {
        return LocalDate.now(ZONE);
    }

    /** Formate un instant au format français (fuseau Europe/Paris). */
    public static String format(Instant instant) {
        return instant == null ? "" : DATE_TIME.format(instant);
    }

    /** Formate une date au format jj/mm/aaaa ; chaîne vide si la date est absente. */
    public static String formatDate(LocalDate date) {
        return date == null ? "" : DATE.format(date);
    }
}
