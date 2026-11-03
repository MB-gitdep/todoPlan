package fr.exemple.todoplan.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.exemple.todoplan.util.Dates;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class TaskTest {

    private static Task task(TaskStatus status, LocalDate due, LocalDate completed, int stepsTotal, int stepsDone) {
        return new Task(1, 1, null, null, null, "t", "", status, TaskPriority.NORMAL,
                null, due, completed, null, stepsTotal, stepsDone);
    }

    @Test
    void progressComesFromStepsWhenThereAreSome() {
        assertEquals(50, task(TaskStatus.IN_PROGRESS, null, null, 4, 2).getProgress());
        assertEquals(0, task(TaskStatus.TODO, null, null, 3, 0).getProgress());
    }

    @Test
    void progressWithoutStepsDependsOnStatus() {
        assertEquals(0, task(TaskStatus.IN_PROGRESS, null, null, 0, 0).getProgress());
        assertEquals(100, task(TaskStatus.DONE, null, null, 0, 0).getProgress());
    }

    @Test
    void doneTaskIsAlwaysComplete() {
        assertEquals(100, task(TaskStatus.DONE, null, null, 4, 1).getProgress());
    }

    @Test
    void overdueOnlyWhenPastDueAndNotDone() {
        LocalDate past = Dates.today().minusDays(3);
        LocalDate future = Dates.today().plusDays(3);
        assertTrue(task(TaskStatus.TODO, past, null, 0, 0).isOverdue());
        assertFalse(task(TaskStatus.DONE, past, past, 0, 0).isOverdue());
        assertFalse(task(TaskStatus.TODO, future, null, 0, 0).isOverdue());
        assertFalse(task(TaskStatus.TODO, null, null, 0, 0).isOverdue());
    }

    @Test
    void delayIsMeasuredToCompletionOrToToday() {
        LocalDate due = LocalDate.of(2026, 1, 10);
        assertEquals(5, task(TaskStatus.DONE, due, due.plusDays(5), 0, 0).getDelayDays());
        assertEquals(0, task(TaskStatus.DONE, due, due.minusDays(2), 0, 0).getDelayDays());
        assertEquals(0, task(TaskStatus.TODO, null, null, 0, 0).getDelayDays());
        assertEquals(Dates.today().toEpochDay() - due.toEpochDay(),
                task(TaskStatus.TODO, due, null, 0, 0).getDelayDays());
    }
}
