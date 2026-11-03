package fr.exemple.todoplan.model;

import fr.exemple.todoplan.util.Dates;
import java.time.LocalDate;

/**
 * Tâche (objet immuable). Les informations du projet (nom, couleur) et le décompte des étapes
 * sont jointes par les requêtes pour éviter de multiplier les accès à la base.
 */
public final class Task {

    private final long id;
    private final long ownerId;
    private final Long projectId;
    private final String projectName;
    private final ProjectColor projectColor;
    private final String title;
    private final String description;
    private final TaskStatus status;
    private final TaskPriority priority;
    private final LocalDate startDate;
    private final LocalDate dueDate;
    private final LocalDate completedDate;
    private final Integer estimatedHours;
    private final int stepsTotal;
    private final int stepsDone;

    /** Constructeur complet : objet de valeur immuable alimenté par les requêtes SQL. */
    public Task(long id, long ownerId, Long projectId, String projectName, ProjectColor projectColor,
                String title, String description, TaskStatus status, TaskPriority priority,
                LocalDate startDate, LocalDate dueDate, LocalDate completedDate, Integer estimatedHours,
                int stepsTotal, int stepsDone) {
        this.id = id;
        this.ownerId = ownerId;
        this.projectId = projectId;
        this.projectName = projectName;
        this.projectColor = projectColor;
        this.title = title;
        this.description = description;
        this.status = status;
        this.priority = priority;
        this.startDate = startDate;
        this.dueDate = dueDate;
        this.completedDate = completedDate;
        this.estimatedHours = estimatedHours;
        this.stepsTotal = stepsTotal;
        this.stepsDone = stepsDone;
    }

    public long getId() {
        return id;
    }

    public long getOwnerId() {
        return ownerId;
    }

    /** Identifiant du projet, ou {@code null} si la tâche n'est rattachée à aucun projet. */
    public Long getProjectId() {
        return projectId;
    }

    public String getProjectName() {
        return projectName;
    }

    public ProjectColor getProjectColor() {
        return projectColor;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public TaskStatus getStatus() {
        return status;
    }

    public TaskPriority getPriority() {
        return priority;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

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

    public String getCompletedDateFormatted() {
        return Dates.formatDate(completedDate);
    }

    public Integer getEstimatedHours() {
        return estimatedHours;
    }

    public int getStepsTotal() {
        return stepsTotal;
    }

    public int getStepsDone() {
        return stepsDone;
    }

    /**
     * Avancement en pourcentage : étapes terminées / étapes totales ; sans étape,
     * 100 si la tâche est terminée et 0 sinon.
     */
    public int getProgress() {
        if (status == TaskStatus.DONE) {
            return 100;
        }
        return stepsTotal == 0 ? 0 : stepsDone * 100 / stepsTotal;
    }

    /** Vrai si la fin prévue est dépassée et que la tâche n'est pas terminée. */
    public boolean isOverdue() {
        return status != TaskStatus.DONE && dueDate != null && dueDate.isBefore(Dates.today());
    }

    /**
     * Retard en jours : pour une tâche terminée, écart entre fin réelle et fin prévue ;
     * sinon, écart entre aujourd'hui et la fin prévue. 0 si dans les temps ou sans date.
     */
    public long getDelayDays() {
        if (dueDate == null) {
            return 0;
        }
        LocalDate reference;
        if (status == TaskStatus.DONE) {
            if (completedDate == null) {
                return 0;
            }
            reference = completedDate;
        } else {
            reference = Dates.today();
        }
        return Math.max(reference.toEpochDay() - dueDate.toEpochDay(), 0);
    }
}
