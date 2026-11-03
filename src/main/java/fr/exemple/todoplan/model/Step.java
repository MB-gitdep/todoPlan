package fr.exemple.todoplan.model;

import fr.exemple.todoplan.util.Dates;
import java.time.LocalDate;

/** Étape d'une tâche, avec son échéance prévue (objet immuable). */
public final class Step {

    private final long id;
    private final long taskId;
    private final String title;
    private final LocalDate dueDate;
    private final boolean done;

    public Step(long id, long taskId, String title, LocalDate dueDate, boolean done) {
        this.id = id;
        this.taskId = taskId;
        this.title = title;
        this.dueDate = dueDate;
        this.done = done;
    }

    public long getId() {
        return id;
    }

    public long getTaskId() {
        return taskId;
    }

    public String getTitle() {
        return title;
    }

    public boolean isDone() {
        return done;
    }

    public String getDueDateFormatted() {
        return Dates.formatDate(dueDate);
    }

    /** Vrai si l'échéance est dépassée et l'étape non terminée. */
    public boolean isOverdue() {
        return !done && dueDate != null && dueDate.isBefore(Dates.today());
    }
}
