package fr.exemple.todoplan.dao;

import fr.exemple.todoplan.db.Database;
import fr.exemple.todoplan.exception.DataAccessException;
import fr.exemple.todoplan.model.DashboardStats;
import fr.exemple.todoplan.model.ProjectColor;
import fr.exemple.todoplan.model.Task;
import fr.exemple.todoplan.model.TaskFilter;
import fr.exemple.todoplan.model.TaskPriority;
import fr.exemple.todoplan.model.TaskStatus;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Accès aux tâches.
 *
 * <p><strong>Sécurité :</strong> requêtes paramétrées uniquement ; le SQL est assemblé à partir de
 * fragments FIXES (jamais de texte venant du client) et chaque requête filtre sur {@code owner_id}.</p>
 */
public class TaskDao {

    /** Plafond de résultats quand le filtre n'en précise pas. */
    private static final int DEFAULT_LIMIT = 500;

    private static final String SELECT_BASE =
            "SELECT t.id, t.owner_id, t.project_id, p.name AS project_name, p.color AS project_color, "
            + "t.title, t.description, t.status, t.priority, t.start_date, t.due_date, t.completed_date, "
            + "t.estimated_hours, "
            + "(SELECT count(*) FROM task_step s WHERE s.task_id = t.id) AS steps_total, "
            + "(SELECT count(*) FROM task_step s WHERE s.task_id = t.id AND s.done) AS steps_done "
            + "FROM task t LEFT JOIN project p ON p.id = t.project_id ";

    /** Recherche multicritère dans les tâches de l'utilisateur. */
    public List<Task> search(long ownerId, TaskFilter filter, LocalDate today) throws DataAccessException {
        StringBuilder sql = new StringBuilder(SELECT_BASE).append("WHERE t.owner_id = ?");
        List<Object> params = new ArrayList<>();
        params.add(ownerId);

        if (filter.getProjectId() != null) {
            sql.append(" AND t.project_id = ?");
            params.add(filter.getProjectId());
        } else if (filter.isWithoutProject()) {
            sql.append(" AND t.project_id IS NULL");
        }
        if (filter.getStatus() != null) {
            sql.append(" AND t.status = ?");
            params.add(filter.getStatus().name());
        }
        if (filter.getPriority() != null) {
            sql.append(" AND t.priority = ?");
            params.add(filter.getPriority().name());
        }
        if (!filter.getQuery().isEmpty()) {
            sql.append(" AND (t.title ILIKE ? ESCAPE '\\' OR t.description ILIKE ? ESCAPE '\\')");
            String pattern = "%" + Sql.escapeLike(filter.getQuery()) + "%";
            params.add(pattern);
            params.add(pattern);
        }
        if (filter.isOverdueOnly()) {
            sql.append(" AND t.status <> 'DONE' AND t.due_date < ?");
            params.add(today);
        }
        if (filter.isHideDone()) {
            sql.append(" AND t.status <> 'DONE'");
        }
        if (filter.getDueFrom() != null) {
            sql.append(" AND t.due_date >= ?");
            params.add(filter.getDueFrom());
        }
        if (filter.getDueTo() != null) {
            sql.append(" AND t.due_date <= ?");
            params.add(filter.getDueTo());
        }

        sql.append(" ORDER BY ").append(orderBy(filter.getSort()));
        sql.append(" LIMIT ").append(filter.getLimit() > 0 ? Math.min(filter.getLimit(), DEFAULT_LIMIT) : DEFAULT_LIMIT);

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            bind(statement, params);
            try (ResultSet rs = statement.executeQuery()) {
                List<Task> tasks = new ArrayList<>();
                while (rs.next()) {
                    tasks.add(map(rs));
                }
                return tasks;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Recherche de tâches impossible", e);
        }
    }

    /** Tâche par identifiant, uniquement si elle appartient à {@code ownerId}. */
    public Optional<Task> findById(long id, long ownerId) throws DataAccessException {
        String sql = SELECT_BASE + "WHERE t.id = ? AND t.owner_id = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            statement.setLong(2, ownerId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Lecture d'une tâche impossible", e);
        }
    }

    public int countByOwner(long ownerId) throws DataAccessException {
        String sql = "SELECT count(*) FROM task WHERE owner_id = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, ownerId);
            try (ResultSet rs = statement.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Comptage des tâches impossible", e);
        }
    }

    /** Crée une tâche (données déjà validées, projet déjà vérifié) et retourne son identifiant. */
    public long create(long ownerId, Long projectId, String title, String description, TaskStatus status,
                       TaskPriority priority, LocalDate start, LocalDate due, Integer hours, LocalDate today)
            throws DataAccessException {
        String sql = "INSERT INTO task (owner_id, project_id, title, description, status, priority, "
                + "start_date, due_date, estimated_hours, completed_date) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, ownerId);
            Sql.setLong(statement, 2, projectId);
            statement.setString(3, title);
            statement.setString(4, description);
            statement.setString(5, status.name());
            statement.setString(6, priority.name());
            Sql.setDate(statement, 7, start);
            Sql.setDate(statement, 8, due);
            Sql.setInt(statement, 9, hours);
            Sql.setDate(statement, 10, status == TaskStatus.DONE ? today : null);
            try (ResultSet rs = statement.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Création d'une tâche impossible", e);
        }
    }

    /**
     * Met à jour une tâche. La date de fin réelle est posée au passage à « Terminée » (et conservée
     * ensuite), puis effacée si la tâche est rouverte.
     */
    public boolean update(long id, long ownerId, Long projectId, String title, String description,
                          TaskStatus status, TaskPriority priority, LocalDate start, LocalDate due,
                          Integer hours, LocalDate today) throws DataAccessException {
        String sql = "UPDATE task SET project_id = ?, title = ?, description = ?, status = ?, priority = ?, "
                + "start_date = ?, due_date = ?, estimated_hours = ?, "
                + "completed_date = CASE WHEN ? = 'DONE' THEN COALESCE(completed_date, ?) ELSE NULL END "
                + "WHERE id = ? AND owner_id = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            Sql.setLong(statement, 1, projectId);
            statement.setString(2, title);
            statement.setString(3, description);
            statement.setString(4, status.name());
            statement.setString(5, priority.name());
            Sql.setDate(statement, 6, start);
            Sql.setDate(statement, 7, due);
            Sql.setInt(statement, 8, hours);
            statement.setString(9, status.name());
            Sql.setDate(statement, 10, today);
            statement.setLong(11, id);
            statement.setLong(12, ownerId);
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Mise à jour d'une tâche impossible", e);
        }
    }

    /** Changement de statut rapide (même règle de date de fin réelle que {@link #update}). */
    public boolean updateStatus(long id, long ownerId, TaskStatus status, LocalDate today)
            throws DataAccessException {
        String sql = "UPDATE task SET status = ?, "
                + "completed_date = CASE WHEN ? = 'DONE' THEN COALESCE(completed_date, ?) ELSE NULL END "
                + "WHERE id = ? AND owner_id = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status.name());
            statement.setString(2, status.name());
            Sql.setDate(statement, 3, today);
            statement.setLong(4, id);
            statement.setLong(5, ownerId);
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Changement de statut impossible", e);
        }
    }

    public boolean delete(long id, long ownerId) throws DataAccessException {
        String sql = "DELETE FROM task WHERE id = ? AND owner_id = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            statement.setLong(2, ownerId);
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Suppression d'une tâche impossible", e);
        }
    }

    /** Compteurs du tableau de bord (par statut + nombre de tâches en retard). */
    public DashboardStats stats(long ownerId, LocalDate today) throws DataAccessException {
        Map<TaskStatus, Integer> counts = new EnumMap<>(TaskStatus.class);
        String byStatus = "SELECT status, count(*) FROM task WHERE owner_id = ? GROUP BY status";
        String lateSql = "SELECT count(*) FROM task WHERE owner_id = ? AND status <> 'DONE' AND due_date < ?";
        try (Connection connection = Database.getConnection()) {
            try (PreparedStatement statement = connection.prepareStatement(byStatus)) {
                statement.setLong(1, ownerId);
                try (ResultSet rs = statement.executeQuery()) {
                    while (rs.next()) {
                        counts.put(TaskStatus.valueOf(rs.getString(1)), rs.getInt(2));
                    }
                }
            }
            int overdue;
            try (PreparedStatement statement = connection.prepareStatement(lateSql)) {
                statement.setLong(1, ownerId);
                statement.setObject(2, today);
                try (ResultSet rs = statement.executeQuery()) {
                    rs.next();
                    overdue = rs.getInt(1);
                }
            }
            return new DashboardStats(counts.getOrDefault(TaskStatus.TODO, 0),
                    counts.getOrDefault(TaskStatus.IN_PROGRESS, 0), counts.getOrDefault(TaskStatus.BLOCKED, 0),
                    counts.getOrDefault(TaskStatus.DONE, 0), overdue);
        } catch (SQLException e) {
            throw new DataAccessException("Calcul des statistiques impossible", e);
        }
    }

    /** Clause ORDER BY choisie dans une liste fermée (jamais construite depuis la saisie). */
    private static String orderBy(TaskFilter.Sort sort) {
        String priorityRank = "CASE t.priority WHEN 'URGENT' THEN 0 WHEN 'HIGH' THEN 1 WHEN 'NORMAL' THEN 2 ELSE 3 END";
        return switch (sort) {
            case PRIORITY -> priorityRank + ", t.due_date NULLS LAST, t.id";
            case CREATED -> "t.created_at DESC, t.id DESC";
            case TITLE -> "lower(t.title), t.id";
            case DUE -> "t.due_date NULLS LAST, " + priorityRank + ", t.id";
        };
    }

    private static void bind(PreparedStatement statement, List<Object> params) throws SQLException {
        for (int i = 0; i < params.size(); i++) {
            Object value = params.get(i);
            int index = i + 1;
            if (value instanceof Long number) {
                statement.setLong(index, number);
            } else if (value instanceof LocalDate date) {
                statement.setObject(index, date);
            } else {
                statement.setString(index, (String) value);
            }
        }
    }

    private Task map(ResultSet rs) throws SQLException {
        String color = rs.getString("project_color");
        return new Task(
                rs.getLong("id"),
                rs.getLong("owner_id"),
                rs.getObject("project_id", Long.class),
                rs.getString("project_name"),
                color == null ? null : ProjectColor.valueOf(color),
                rs.getString("title"),
                rs.getString("description"),
                TaskStatus.valueOf(rs.getString("status")),
                TaskPriority.valueOf(rs.getString("priority")),
                rs.getObject("start_date", LocalDate.class),
                rs.getObject("due_date", LocalDate.class),
                rs.getObject("completed_date", LocalDate.class),
                rs.getObject("estimated_hours", Integer.class),
                rs.getInt("steps_total"),
                rs.getInt("steps_done"));
    }
}
