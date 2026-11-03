package fr.exemple.todoplan.model;

/** Compteurs du tableau de bord. */
public final class DashboardStats {

    private final int todo;
    private final int inProgress;
    private final int blocked;
    private final int done;
    private final int overdue;

    public DashboardStats(int todo, int inProgress, int blocked, int done, int overdue) {
        this.todo = todo;
        this.inProgress = inProgress;
        this.blocked = blocked;
        this.done = done;
        this.overdue = overdue;
    }

    public int getTodo() {
        return todo;
    }

    public int getInProgress() {
        return inProgress;
    }

    public int getBlocked() {
        return blocked;
    }

    public int getDone() {
        return done;
    }

    public int getOverdue() {
        return overdue;
    }

    public int getTotal() {
        return todo + inProgress + blocked + done;
    }
}
