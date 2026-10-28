package fr.exemple.webbase.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.exemple.webbase.exception.ValidationException;
import org.junit.jupiter.api.Test;

class ValidationTest {

    @Test
    void titleIsTrimmed() throws Exception {
        assertEquals("Courses", Validation.noteTitle("  Courses  "));
    }

    @Test
    void emptyOrNullTitleIsRejected() {
        assertThrows(ValidationException.class, () -> Validation.noteTitle("   "));
        assertThrows(ValidationException.class, () -> Validation.noteTitle(null));
    }

    @Test
    void tooLongTitleIsRejected() {
        assertThrows(ValidationException.class, () -> Validation.noteTitle("x".repeat(101)));
    }

    @Test
    void controlCharactersInTitleAreRejected() {
        assertThrows(ValidationException.class, () -> Validation.noteTitle("a\nb"));
        assertThrows(ValidationException.class, () -> Validation.noteTitle("a\u0000b"));
    }

    @Test
    void contentAllowsNewlinesButNotOtherControlChars() throws Exception {
        assertEquals("ligne 1\nligne 2", Validation.noteContent("ligne 1\nligne 2"));
        assertThrows(ValidationException.class, () -> Validation.noteContent("a\u0007b"));
    }

    @Test
    void nullContentBecomesEmpty() throws Exception {
        assertEquals("", Validation.noteContent(null));
    }

    @Test
    void tooLongContentIsRejected() {
        assertThrows(ValidationException.class, () -> Validation.noteContent("x".repeat(2001)));
    }
}
