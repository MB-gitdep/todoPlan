package fr.exemple.todoplan.model;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Valeurs du formulaire de tâche, <strong>sous forme de texte</strong> : on peut ainsi réafficher
 * exactement ce que l'utilisateur a saisi quand la validation échoue.
 */
public final class TaskForm {

    private final String title;
    private final String description;
    private final String status;
    private final String priority;
    private final String projectId;
    private final String startDate;
    private final String dueDate;
    private final String estimatedHours;

    public TaskForm(String title, String description, String status, String priority,
                    String projectId, String startDate, String dueDate, String estimatedHours) {
        this.title = title;
        this.description = description;
        this.status = status;
        this.priority = priority;
        this.projectId = projectId;
        this.startDate = startDate;
        this.dueDate = dueDate;
        this.estimatedHours = estimatedHours;
    }

    /** Formulaire vide avec les valeurs par défaut d'une nouvelle tâche. */
    public static TaskForm blank(String projectId) {
        return new TaskForm("", "", TaskStatus.TODO.name(), TaskPriority.NORMAL.name(),
                projectId == null ? "" : projectId, "", "", "");
    }

    /** Formulaire prérempli depuis une tâche existante. */
    public static TaskForm from(Task task) {
        return new TaskForm(task.getTitle(), task.getDescription(), task.getStatus().name(),
                task.getPriority().name(), task.getProjectId() == null ? "" : task.getProjectId().toString(),
                task.getStartDateIso(), task.getDueDateIso(),
                task.getEstimatedHours() == null ? "" : task.getEstimatedHours().toString());
    }

    /** Formulaire reconstruit depuis la requête (pour réafficher la saisie après une erreur). */
    public static TaskForm from(HttpServletRequest request) {
        return new TaskForm(nz(request.getParameter("title")), nz(request.getParameter("description")),
                nz(request.getParameter("status")), nz(request.getParameter("priority")),
                nz(request.getParameter("project")), nz(request.getParameter("startDate")),
                nz(request.getParameter("dueDate")), nz(request.getParameter("estimatedHours")));
    }

    private static String nz(String value) {
        return value == null ? "" : value;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getStatus() {
        return status;
    }

    public String getPriority() {
        return priority;
    }

    public String getProjectId() {
        return projectId;
    }

    public String getStartDate() {
        return startDate;
    }

    public String getDueDate() {
        return dueDate;
    }

    public String getEstimatedHours() {
        return estimatedHours;
    }
}
