package fr.exemple.todoplan.security;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PasswordHasherTest {

    @Test
    void goodPasswordIsAccepted() {
        String stored = PasswordHasher.hash("correct horse battery".toCharArray());
        assertTrue(PasswordHasher.verify("correct horse battery".toCharArray(), stored));
    }

    @Test
    void wrongPasswordIsRejected() {
        String stored = PasswordHasher.hash("correct horse battery".toCharArray());
        assertFalse(PasswordHasher.verify("wrong password".toCharArray(), stored));
    }

    @Test
    void samePasswordGivesDifferentHashes() {
        // Le sel aléatoire rend chaque empreinte unique
        assertNotEquals(PasswordHasher.hash("abc".toCharArray()), PasswordHasher.hash("abc".toCharArray()));
    }

    @Test
    void malformedHashNeverThrowsAndIsRejected() {
        char[] pw = "abc".toCharArray();
        assertFalse(PasswordHasher.verify(pw, null));
        assertFalse(PasswordHasher.verify(pw, ""));
        assertFalse(PasswordHasher.verify(pw, "n'importe quoi"));
        assertFalse(PasswordHasher.verify(pw, "pbkdf2_sha256$abc$@@@$@@@"));
        assertFalse(PasswordHasher.verify(pw, "pbkdf2_sha256$999999999$AAAA$AAAA"));
        assertFalse(PasswordHasher.verify(null, PasswordHasher.DUMMY_HASH));
    }
}
