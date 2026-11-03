package fr.exemple.todoplan.model;

/** État d'avancement d'un projet. */
public enum ProjectStatus {
    ACTIVE("Actif"),
    ON_HOLD("En pause"),
    DONE("Terminé"),
    ARCHIVED("Archivé");

    private final String label;

    ProjectStatus(String label) {
        this.label = label;
    }

    /** Libellé français affiché dans les pages. */
    public String getLabel() {
        return label;
    }
}
