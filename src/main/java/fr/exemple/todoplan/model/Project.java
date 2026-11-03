package fr.exemple.todoplan.model;

import fr.exemple.todoplan.util.Dates;
import java.time.LocalDate;

/**
 * Projet (objet immuable). Les compteurs {@code taskCount} / {@code doneCount} sont remplis
 * par les requêtes de liste ; ils valent 0 quand le projet est lu seul.
 */
public final class Project {

    private final long id;
    private final long ownerId;
    private final String name;
    private final String description;
    private final ProjectStatus status;
    private final ProjectColor color;
    private final LocalDate startDate;
    private final LocalDate dueDate;
    private final int taskCount;
    private final int doneCount;

    public Project(long id, long ownerId, String name, String description, ProjectStatus status,
                   ProjectColor color, LocalDate startDate, LocalDate dueDate, int taskCount, int doneCount) {
        this.id = id;
        this.ownerId = ownerId;
        this.name = name;
        this.description = description;
        this.status = status;
        this.color = color;
        this.startDate = startDate;
        this.dueDate = dueDate;
        this.taskCount = taskCount;
        this.doneCount = doneCount;
    }

    public long getId() {
        return id;
    }

    public long getOwnerId() {
        return ownerId;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public ProjectStatus getStatus() {
        return status;
    }

    public ProjectColor getColor() {
        return color;
    }

    /** Date au format ISO (valeur des champs {@code <input type="date">}), ou chaîne vide. */
    public String getStartDateIso() {
        return startDate == null ? "" : startDate.toString();
    }

    public String getDueDateIso() {
        return dueDate == null ? "" : dueDate.toString();
    }

    public String getStartDateFormatted() {
        return Dates.formatDate(startDate);
    }

    public String getDueDateFormatted() {
        return Dates.formatDate(dueDate);
    }

    public int getTaskCount() {
        return taskCount;
    }

    public int getDoneCount() {
        return doneCount;
    }

    /** Avancement du projet en pourcentage (tâches terminées / tâches totales). */
    public int getProgress() {
        return taskCount == 0 ? 0 : doneCount * 100 / taskCount;
    }

    /** Vrai si l'échéance est dépassée alors que le projet n'est ni terminé ni archivé. */
    public boolean isOverdue() {
        return dueDate != null && dueDate.isBefore(Dates.today())
                && status != ProjectStatus.DONE && status != ProjectStatus.ARCHIVED;
    }
}
