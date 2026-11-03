package fr.exemple.todoplan.service;

import fr.exemple.todoplan.model.AgendaEvent;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Génère un fichier iCalendar (.ics, RFC 5545) importable dans Thunderbird, Google Agenda, Outlook, etc.
 *
 * <p>Chaque événement de l'agenda devient un événement « journée entière ». Les textes sont échappés
 * (point-virgule, virgule, retour à la ligne) et les lignes longues repliées comme l'exige la norme :
 * un titre contenant des caractères spéciaux ne peut donc pas casser le fichier ni y injecter de champs.</p>
 */
public final class IcsWriter {

    private static final String CRLF = "\r\n";
    private static final DateTimeFormatter STAMP =
            DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC);
    private static final DateTimeFormatter DAY = DateTimeFormatter.BASIC_ISO_DATE;
    private static final int MAX_LINE_BYTES = 75;

    private IcsWriter() {
    }

    /** Construit le contenu complet du calendrier. */
    public static String write(List<AgendaEvent> events, Instant now) {
        StringBuilder out = new StringBuilder();
        line(out, "BEGIN:VCALENDAR");
        line(out, "VERSION:2.0");
        line(out, "PRODID:-//todoPlan//FR");
        line(out, "CALSCALE:GREGORIAN");
        line(out, "METHOD:PUBLISH");
        line(out, "X-WR-CALNAME:todoPlan");
        for (AgendaEvent event : events) {
            String title = event.getTitle();
            String summary = switch (event.getType()) {
                case TASK_START -> "Début : " + title;
                case TASK_DUE -> "Fin prévue : " + title;
                case STEP_DUE -> "Étape : " + title + " (" + event.getTaskTitle() + ")";
            };
            if (event.isDone()) {
                summary = "[Terminé] " + summary;
            }
            line(out, "BEGIN:VEVENT");
            // UID stable : le même événement garde le même identifiant à chaque export
            line(out, "UID:" + event.getType().name().toLowerCase() + "-" + event.getTaskId() + "-"
                    + DAY.format(event.getDate()) + "-" + Integer.toHexString(title.hashCode()) + "@todoplan");
            line(out, "DTSTAMP:" + STAMP.format(now));
            line(out, "DTSTART;VALUE=DATE:" + DAY.format(event.getDate()));
            // En iCalendar, la fin d'un événement « journée entière » est exclusive : jour suivant
            line(out, "DTEND;VALUE=DATE:" + DAY.format(event.getDate().plusDays(1)));
            line(out, "SUMMARY:" + escape(summary));
            line(out, "TRANSP:TRANSPARENT");
            line(out, "END:VEVENT");
        }
        line(out, "END:VCALENDAR");
        return out.toString();
    }

    /** Échappe un texte selon la RFC 5545 (et retire les caractères de contrôle). */
    static String escape(String text) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '\\' -> out.append("\\\\");
                case ';' -> out.append("\\;");
                case ',' -> out.append("\\,");
                case '\n' -> out.append("\\n");
                default -> {
                    if (!Character.isISOControl(c)) {
                        out.append(c);
                    }
                }
            }
        }
        return out.toString();
    }

    /** Replie une ligne à 75 octets maximum (les suites commencent par une espace), sans couper un caractère. */
    static String fold(String text) {
        StringBuilder out = new StringBuilder();
        int bytesInLine = 0;
        int i = 0;
        while (i < text.length()) {
            int codePoint = text.codePointAt(i);
            int size = new String(Character.toChars(codePoint)).getBytes(StandardCharsets.UTF_8).length;
            if (bytesInLine + size > MAX_LINE_BYTES) {
                out.append(CRLF).append(' ');
                bytesInLine = 1; // l'espace de continuation compte dans la limite
            }
            out.appendCodePoint(codePoint);
            bytesInLine += size;
            i += Character.charCount(codePoint);
        }
        return out.toString();
    }

    private static void line(StringBuilder out, String text) {
        out.append(fold(text)).append(CRLF);
    }
}
