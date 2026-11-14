package fr.exemple.todoplan.security;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

class LoginAttemptTrackerTest {

    private final AtomicLong now = new AtomicLong(1_000_000);
    private final LoginAttemptTracker tracker = new LoginAttemptTracker(3, 60_000, now::get);

    @Test
    void blocksAfterMaxAttempts() {
        tracker.recordFailure("a");
        tracker.recordFailure("a");
        assertFalse(tracker.isBlocked("a"));
        tracker.recordFailure("a");
        assertTrue(tracker.isBlocked("a"));
    }

    @Test
    void otherKeysAreNotAffected() {
        for (int i = 0; i < 3; i++) {
            tracker.recordFailure("a");
        }
        assertFalse(tracker.isBlocked("b"));
    }

    @Test
    void unblocksOnceWindowHasPassed() {
        for (int i = 0; i < 3; i++) {
            tracker.recordFailure("a");
        }
        now.addAndGet(60_001);
        assertFalse(tracker.isBlocked("a"));
    }

    @Test
    void resetClearsHistory() {
        for (int i = 0; i < 3; i++) {
            tracker.recordFailure("a");
        }
        tracker.reset("a");
        assertFalse(tracker.isBlocked("a"));
    }

    @Test
    void anExplicitLimitOverridesTheDefaultOne() {
        for (int i = 0; i < 3; i++) {
            tracker.recordFailure("ip|*");
        }
        assertTrue(tracker.isBlocked("ip|*"));          // seuil par défaut (3) atteint
        assertFalse(tracker.isBlocked("ip|*", 12));     // seuil plus large : pas encore bloqué
        assertTrue(tracker.isBlocked("ip|*", 3));
    }

    @Test
    void failuresOnOtherUsernamesStillCountAgainstTheWholeAddress() {
        // Simule un attaquant qui change d'identifiant à chaque série d'essais
        for (int i = 0; i < 12; i++) {
            tracker.recordFailure("1.2.3.4|user" + i);
            tracker.recordFailure("1.2.3.4|*");
        }
        assertFalse(tracker.isBlocked("1.2.3.4|user0"));   // chaque identifiant reste sous son seuil
        assertTrue(tracker.isBlocked("1.2.3.4|*", 12));    // mais l'adresse, elle, est bloquée
    }
}
