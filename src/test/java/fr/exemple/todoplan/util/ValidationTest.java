package fr.exemple.todoplan.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.exemple.todoplan.exception.ValidationException;
import fr.exemple.todoplan.model.TaskStatus;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class ValidationTest {

    @Test
    void titleIsTrimmed() throws Exception {
        assertEquals("Courses", Validation.title("  Courses  "));
    }

    @Test
    void emptyOrNullTitleIsRejected() {
        assertThrows(ValidationException.class, () -> Validation.title("   "));
        assertThrows(ValidationException.class, () -> Validation.title(null));
        assertThrows(ValidationException.class, () -> Validation.name(""));
    }

    @Test
    void tooLongTitleIsRejected() {
        assertThrows(ValidationException.class, () -> Validation.title("x".repeat(101)));
    }

    @Test
    void controlCharactersInTitleAreRejected() {
        assertThrows(ValidationException.class, () -> Validation.title("a\nb"));
        assertThrows(ValidationException.class, () -> Validation.title("a\u0000b"));
    }

    @Test
    void descriptionAllowsNewlinesButNotOtherControlChars() throws Exception {
        assertEquals("ligne 1\nligne 2", Validation.description("ligne 1\nligne 2"));
        assertThrows(ValidationException.class, () -> Validation.description("a\u0007b"));
    }

    @Test
    void nullDescriptionBecomesEmptyAndTooLongIsRejected() throws Exception {
        assertEquals("", Validation.description(null));
        assertThrows(ValidationException.class, () -> Validation.description("x".repeat(2001)));
    }

    @Test
    void optionalDateParsesIsoAndAcceptsBlank() throws Exception {
        assertEquals(LocalDate.of(2026, 11, 3), Validation.optionalDate("2026-11-03", "Début"));
        assertNull(Validation.optionalDate("", "Début"));
        assertNull(Validation.optionalDate(null, "Début"));
    }

    @Test
    void invalidOrOutOfRangeDatesAreRejected() {
        assertThrows(ValidationException.class, () -> Validation.optionalDate("03/11/2026", "Début"));
        assertThrows(ValidationException.class, () -> Validation.optionalDate("2026-02-30", "Début"));
        assertThrows(ValidationException.class, () -> Validation.optionalDate("1999-01-01", "Début"));
        assertThrows(ValidationException.class, () -> Validation.optionalDate("2101-01-01", "Début"));
    }

    @Test
    void dueDateCannotPrecedeStartDate() throws Exception {
        LocalDate start = LocalDate.of(2026, 11, 10);
        Validation.dateOrder(start, start);                       // même jour : accepté
        Validation.dateOrder(start, null);                        // une seule date : accepté
        assertThrows(ValidationException.class, () -> Validation.dateOrder(start, start.minusDays(1)));
    }

    @Test
    void hoursMustBeIntegerWithinBounds() throws Exception {
        assertNull(Validation.optionalHours(" "));
        assertEquals(12, Validation.optionalHours("12"));
        assertThrows(ValidationException.class, () -> Validation.optionalHours("-1"));
        assertThrows(ValidationException.class, () -> Validation.optionalHours("10001"));
        assertThrows(ValidationException.class, () -> Validation.optionalHours("1.5"));
    }

    @Test
    void enumValuesComeFromAClosedList() throws Exception {
        assertEquals(TaskStatus.DONE, Validation.enumValue(TaskStatus.class, "DONE", "Statut"));
        assertThrows(ValidationException.class, () -> Validation.enumValue(TaskStatus.class, "done", "Statut"));
        assertThrows(ValidationException.class, () -> Validation.enumValue(TaskStatus.class, null, "Statut"));
        assertThrows(ValidationException.class, () -> Validation.enumValue(TaskStatus.class, "DROP TABLE", "Statut"));
    }

    @Test
    void idMustBePositiveNumber() throws Exception {
        assertEquals(42L, Validation.id("42"));
        assertThrows(ValidationException.class, () -> Validation.id("0"));
        assertThrows(ValidationException.class, () -> Validation.id("-3"));
        assertThrows(ValidationException.class, () -> Validation.id("abc"));
        assertThrows(ValidationException.class, () -> Validation.id(null));
    }

    @Test
    void searchTextIsCleanedAndTruncated() {
        assertEquals("", Validation.searchText(null));
        assertEquals("a b", Validation.searchText("a\nb"));
        assertEquals(100, Validation.searchText("x".repeat(500)).length());
    }
}
