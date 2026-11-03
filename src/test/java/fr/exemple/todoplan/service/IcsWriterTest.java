package fr.exemple.todoplan.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.exemple.todoplan.model.AgendaEvent;
import fr.exemple.todoplan.model.AgendaEvent.Type;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class IcsWriterTest {

    private static final Instant NOW = Instant.parse("2026-11-02T22:00:00Z");

    @Test
    void escapesSpecialCharacters() {
        assertEquals("a\\;b\\,c\\\\d\\ne", IcsWriter.escape("a;b,c\\d\ne"));
        assertEquals("ab", IcsWriter.escape("a\u0000b"));
    }

    @Test
    void foldsLongLinesAtSeventyFiveBytesWithoutCuttingCharacters() {
        String folded = IcsWriter.fold("SUMMARY:" + "é".repeat(100));
        for (String part : folded.split("\r\n")) {
            assertTrue(part.getBytes(StandardCharsets.UTF_8).length <= 75, "ligne trop longue : " + part.length());
        }
        // Une fois déplié, le texte est identique à l'original
        assertEquals("SUMMARY:" + "é".repeat(100), folded.replace("\r\n ", ""));
    }

    @Test
    void producesAValidAllDayCalendar() {
        AgendaEvent due = new AgendaEvent(LocalDate.of(2026, 12, 31), Type.TASK_DUE, 7L, "Livrer, v1", "Livrer, v1", null, false);
        String ics = IcsWriter.write(List.of(due), NOW);
        assertTrue(ics.startsWith("BEGIN:VCALENDAR\r\n"));
        assertTrue(ics.endsWith("END:VCALENDAR\r\n"));
        assertTrue(ics.contains("DTSTART;VALUE=DATE:20261231\r\n"));
        assertTrue(ics.contains("DTEND;VALUE=DATE:20270101\r\n"));   // fin exclusive : jour suivant
        assertTrue(ics.contains("SUMMARY:Fin prévue : Livrer\\, v1\r\n"));
        assertTrue(ics.contains("DTSTAMP:20261102T220000Z\r\n"));
    }

    @Test
    void aTitleCannotInjectIcsFields() {
        AgendaEvent hostile = new AgendaEvent(LocalDate.of(2026, 5, 5), Type.TASK_START, 1L,
                "x\r\nEND:VEVENT\r\nBEGIN:VEVENT\r\nSUMMARY:piège", "t", null, false);
        String ics = IcsWriter.write(List.of(hostile), NOW);
        // Le titre piégé reste confiné dans la ligne SUMMARY : il n'existe qu'UN événement,
        // et aucune ligne ne commence par les mots-clés injectés.
        List<String> lines = List.of(ics.split("\r\n"));
        assertEquals(1, lines.stream().filter("BEGIN:VEVENT"::equals).count());
        assertEquals(1, lines.stream().filter("END:VEVENT"::equals).count());
        assertEquals(1, lines.stream().filter(l -> l.startsWith("SUMMARY:")).count());
    }

    @Test
    void doneEventsAreMarkedAndStepsMentionTheirTask() {
        AgendaEvent step = new AgendaEvent(LocalDate.of(2026, 5, 5), Type.STEP_DUE, 2L, "Relire", "Rapport", null, true);
        String ics = IcsWriter.write(List.of(step), NOW);
        assertTrue(ics.contains("SUMMARY:[Terminé] Étape : Relire (Rapport)"));
    }
}
