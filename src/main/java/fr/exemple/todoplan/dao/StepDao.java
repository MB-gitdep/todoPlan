package fr.exemple.todoplan.dao;

import fr.exemple.todoplan.db.Database;
import fr.exemple.todoplan.exception.DataAccessException;
import fr.exemple.todoplan.model.Step;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Accès aux étapes des tâches.
 *
 * <p>Une étape n'a pas de propriétaire propre : chaque requête passe par la tâche
 * ({@code task.owner_id}) pour vérifier que l'étape appartient bien à l'utilisateur.</p>
 */
public class StepDao {

    /** Étapes d'une tâche de l'utilisateur, dans l'ordre de création. */
    public List<Step> findByTask(long taskId, long ownerId) throws DataAccessException {
        String sql = "SELECT s.id, s.task_id, s.title, s.due_date, s.done FROM task_step s "
                + "JOIN task t ON t.id = s.task_id WHERE s.task_id = ? AND t.owner_id = ? "
                + "ORDER BY s.position, s.id";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, taskId);
            statement.setLong(2, ownerId);
            try (ResultSet rs = statement.executeQuery()) {
                List<Step> steps = new ArrayList<>();
                while (rs.next()) {
                    steps.add(new Step(rs.getLong("id"), rs.getLong("task_id"), rs.getString("title"),
                            rs.getObject("due_date", LocalDate.class), rs.getBoolean("done")));
                }
                return steps;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Lecture des étapes impossible", e);
        }
    }

    public int countByTask(long taskId, long ownerId) throws DataAccessException {
        String sql = "SELECT count(*) FROM task_step s JOIN task t ON t.id = s.task_id "
                + "WHERE s.task_id = ? AND t.owner_id = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, taskId);
            statement.setLong(2, ownerId);
            try (ResultSet rs = statement.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Comptage des étapes impossible", e);
        }
    }

    /** Ajoute une étape en fin de liste ; {@code false} si la tâche n'existe pas ou n'est pas à l'utilisateur. */
    public boolean add(long taskId, long ownerId, String title, LocalDate due) throws DataAccessException {
        String sql = "INSERT INTO task_step (task_id, title, due_date, position) "
                + "SELECT t.id, ?, ?, COALESCE((SELECT max(position) + 1 FROM task_step WHERE task_id = t.id), 0) "
                + "FROM task t WHERE t.id = ? AND t.owner_id = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, title);
            Sql.setDate(statement, 2, due);
            statement.setLong(3, taskId);
            statement.setLong(4, ownerId);
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Ajout d'une étape impossible", e);
        }
    }

    /** Inverse l'état « terminée » d'une étape de l'utilisateur. */
    public boolean toggle(long stepId, long ownerId) throws DataAccessException {
        String sql = "UPDATE task_step s SET done = NOT s.done FROM task t "
                + "WHERE s.id = ? AND t.id = s.task_id AND t.owner_id = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, stepId);
            statement.setLong(2, ownerId);
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Modification d'une étape impossible", e);
        }
    }

    public boolean delete(long stepId, long ownerId) throws DataAccessException {
        String sql = "DELETE FROM task_step s USING task t "
                + "WHERE s.id = ? AND t.id = s.task_id AND t.owner_id = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, stepId);
            statement.setLong(2, ownerId);
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Suppression d'une étape impossible", e);
        }
    }
}
