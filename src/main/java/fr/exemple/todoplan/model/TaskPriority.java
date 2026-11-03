package fr.exemple.todoplan.model;

/** Priorité d'une tâche. */
public enum TaskPriority {
    LOW("Basse", "pr-low"),
    NORMAL("Normale", "pr-normal"),
    HIGH("Haute", "pr-high"),
    URGENT("Urgente", "pr-urgent");

    private final String label;
    private final String cssClass;

    TaskPriority(String label, String cssClass) {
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
