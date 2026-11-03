package fr.exemple.todoplan.model;

import java.time.LocalDate;

/**
 * Événement affiché dans l'agenda : début d'une tâche, fin prévue d'une tâche ou échéance d'une étape.
 */
public final class AgendaEvent {

    /** Nature de l'événement (libellé et classe CSS pour l'affichage). */
    public enum Type {
        TASK_START("Début", "ev-start"),
        TASK_DUE("Fin prévue", "ev-due"),
        STEP_DUE("Étape", "ev-step");

        private final String label;
        private final String cssClass;

        Type(String label, String cssClass) {
            this.label = label;
            this.cssClass = cssClass;
        }

        public String getLabel() {
            return label;
        }

        public String getCssClass() {
            return cssClass;
        }
    }

    private final LocalDate date;
    private final Type type;
    private final long taskId;
    private final String title;
    private final String taskTitle;
    private final ProjectColor projectColor;
    private final boolean done;

    public AgendaEvent(LocalDate date, Type type, long taskId, String title, String taskTitle,
                       ProjectColor projectColor, boolean done) {
        this.date = date;
        this.type = type;
        this.taskId = taskId;
        this.title = title;
        this.taskTitle = taskTitle;
        this.projectColor = projectColor;
        this.done = done;
    }

    public LocalDate getDate() {
        return date;
    }

    public Type getType() {
        return type;
    }

    public long getTaskId() {
        return taskId;
    }

    /** Libellé de l'événement : titre de la tâche, ou titre de l'étape pour STEP_DUE. */
    public String getTitle() {
        return title;
    }

    public String getTaskTitle() {
        return taskTitle;
    }

    /** Couleur du projet, ou {@code null} pour une tâche sans projet. */
    public ProjectColor getProjectColor() {
        return projectColor;
    }

    /** Classe CSS de couleur ({@code c-none} si aucun projet). */
    public String getColorClass() {
        return projectColor == null ? "c-none" : projectColor.getCssClass();
    }

    /** Vrai si la tâche (ou l'étape) est terminée : l'événement est alors affiché barré. */
    public boolean isDone() {
        return done;
    }

    public boolean isOverdue() {
        return !done && type != Type.TASK_START && date.isBefore(fr.exemple.todoplan.util.Dates.today());
    }
}
