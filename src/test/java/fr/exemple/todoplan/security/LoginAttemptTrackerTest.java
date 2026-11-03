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
}
