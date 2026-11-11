package fr.exemple.todoplan.util;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Dates : fuseau de référence de l'application et formatage pour l'affichage.
 */
public final class Dates {

    /**
     * Fuseau de référence de l'application (réglage « Fuseau horaire », Europe/Paris par défaut) :
     * « aujourd'hui » est calculé dans ce fuseau, quel que soit celui du serveur.
     */
    private static volatile ZoneId zone = ZoneId.of("Europe/Paris");

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private Dates() {
    }

    /** Change le fuseau de référence (appelé quand les réglages sont chargés). */
    public static void setZone(ZoneId newZone) {
        zone = newZone;
    }

    /** Date du jour dans le fuseau de l'application. */
    public static LocalDate today() {
        return LocalDate.now(zone);
    }

    /** Formate un instant au format français, dans le fuseau de l'application. */
    public static String format(Instant instant) {
        return instant == null ? "" : DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(zone).format(instant);
    }

    /** Formate une date au format jj/mm/aaaa ; chaîne vide si la date est absente. */
    public static String formatDate(LocalDate date) {
        return date == null ? "" : DATE.format(date);
    }
}
