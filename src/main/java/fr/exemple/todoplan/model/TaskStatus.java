package fr.exemple.todoplan.model;

/** État d'une tâche. */
public enum TaskStatus {
    TODO("À faire", "st-todo"),
    IN_PROGRESS("En cours", "st-progress"),
    BLOCKED("Bloquée", "st-blocked"),
    DONE("Terminée", "st-done");

    private final String label;
    private final String cssClass;

    TaskStatus(String label, String cssClass) {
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
