package fr.exemple.todoplan.model;

import java.time.LocalDate;

/**
 * Critères de recherche de tâches. Tous facultatifs ; l'utilisateur est toujours imposé séparément
 * par le DAO (on ne peut donc jamais chercher chez quelqu'un d'autre).
 */
public final class TaskFilter {

    /** Tris possibles : liste fermée, jamais un nom de colonne venant du client. */
    public enum Sort {
        DUE("Fin prévue"),
        PRIORITY("Priorité"),
        CREATED("Plus récentes"),
        TITLE("Titre");

        private final String label;

        Sort(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    private Long projectId;
    private boolean withoutProject;
    private TaskStatus status;
    private TaskPriority priority;
    private String query = "";
    private boolean overdueOnly;
    private boolean hideDone;
    private LocalDate dueFrom;
    private LocalDate dueTo;
    private Sort sort = Sort.DUE;
    private int limit;

    public Long getProjectId() {
        return projectId;
    }

    public void setProjectId(Long projectId) {
        this.projectId = projectId;
    }

    public boolean isWithoutProject() {
        return withoutProject;
    }

    public void setWithoutProject(boolean withoutProject) {
        this.withoutProject = withoutProject;
    }

    public TaskStatus getStatus() {
        return status;
    }

    public void setStatus(TaskStatus status) {
        this.status = status;
    }

    public TaskPriority getPriority() {
        return priority;
    }

    public void setPriority(TaskPriority priority) {
        this.priority = priority;
    }

    public String getQuery() {
        return query;
    }

    public void setQuery(String query) {
        this.query = query == null ? "" : query;
    }

    public boolean isOverdueOnly() {
        return overdueOnly;
    }

    public void setOverdueOnly(boolean overdueOnly) {
        this.overdueOnly = overdueOnly;
    }

    public boolean isHideDone() {
        return hideDone;
    }

    public void setHideDone(boolean hideDone) {
        this.hideDone = hideDone;
    }

    public LocalDate getDueFrom() {
        return dueFrom;
    }

    public void setDueFrom(LocalDate dueFrom) {
        this.dueFrom = dueFrom;
    }

    public LocalDate getDueTo() {
        return dueTo;
    }

    public void setDueTo(LocalDate dueTo) {
        this.dueTo = dueTo;
    }

    public Sort getSort() {
        return sort;
    }

    public void setSort(Sort sort) {
        this.sort = sort == null ? Sort.DUE : sort;
    }

    /** Nombre maximal de résultats (0 = plafond par défaut du DAO). */
    public int getLimit() {
        return limit;
    }

    public void setLimit(int limit) {
        this.limit = limit;
    }
}
