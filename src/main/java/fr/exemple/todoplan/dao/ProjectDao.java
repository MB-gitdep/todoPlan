package fr.exemple.todoplan.dao;

import fr.exemple.todoplan.db.Database;
import fr.exemple.todoplan.exception.DataAccessException;
import fr.exemple.todoplan.model.Project;
import fr.exemple.todoplan.model.ProjectColor;
import fr.exemple.todoplan.model.ProjectStatus;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Accès aux projets. Toutes les requêtes sont paramétrées et filtrent sur {@code owner_id} :
 * un utilisateur ne voit et ne modifie que ses propres projets.
 */
public class ProjectDao {

    /** Projet + nombre de tâches (total et terminées) calculés par sous-requêtes. */
    private static final String SELECT_WITH_COUNTS =
            "SELECT p.id, p.owner_id, p.name, p.description, p.status, p.color, p.start_date, p.due_date, "
            + "(SELECT count(*) FROM task t WHERE t.project_id = p.id) AS task_count, "
            + "(SELECT count(*) FROM task t WHERE t.project_id = p.id AND t.status = 'DONE') AS done_count "
            + "FROM project p ";

    /** Projets de l'utilisateur : actifs d'abord, puis par nom. */
    public List<Project> findByOwner(long ownerId) throws DataAccessException {
        String sql = SELECT_WITH_COUNTS + "WHERE p.owner_id = ? ORDER BY "
                + "CASE p.status WHEN 'ACTIVE' THEN 0 WHEN 'ON_HOLD' THEN 1 WHEN 'DONE' THEN 2 ELSE 3 END, "
                + "lower(p.name)";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, ownerId);
            try (ResultSet rs = statement.executeQuery()) {
                List<Project> projects = new ArrayList<>();
                while (rs.next()) {
                    projects.add(map(rs));
                }
                return projects;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Lecture des projets impossible", e);
        }
    }

    /** Projet par identifiant, uniquement s'il appartient à {@code ownerId}. */
    public Optional<Project> findById(long id, long ownerId) throws DataAccessException {
        String sql = SELECT_WITH_COUNTS + "WHERE p.id = ? AND p.owner_id = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            statement.setLong(2, ownerId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Lecture d'un projet impossible", e);
        }
    }

    public int countByOwner(long ownerId) throws DataAccessException {
        String sql = "SELECT count(*) FROM project WHERE owner_id = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, ownerId);
            try (ResultSet rs = statement.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Comptage des projets impossible", e);
        }
    }

    /** Crée un projet (données déjà validées) et retourne son identifiant. */
    public long create(long ownerId, String name, String description, ProjectStatus status,
                       ProjectColor color, LocalDate start, LocalDate due) throws DataAccessException {
        String sql = "INSERT INTO project (owner_id, name, description, status, color, start_date, due_date) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?) RETURNING id";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, ownerId);
            statement.setString(2, name);
            statement.setString(3, description);
            statement.setString(4, status.name());
            statement.setString(5, color.name());
            Sql.setDate(statement, 6, start);
            Sql.setDate(statement, 7, due);
            try (ResultSet rs = statement.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Création d'un projet impossible", e);
        }
    }

    /** Met à jour un projet ; retourne {@code false} s'il n'existe pas ou n'appartient pas à l'utilisateur. */
    public boolean update(long id, long ownerId, String name, String description, ProjectStatus status,
                          ProjectColor color, LocalDate start, LocalDate due) throws DataAccessException {
        String sql = "UPDATE project SET name = ?, description = ?, status = ?, color = ?, "
                + "start_date = ?, due_date = ? WHERE id = ? AND owner_id = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, name);
            statement.setString(2, description);
            statement.setString(3, status.name());
            statement.setString(4, color.name());
            Sql.setDate(statement, 5, start);
            Sql.setDate(statement, 6, due);
            statement.setLong(7, id);
            statement.setLong(8, ownerId);
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Mise à jour d'un projet impossible", e);
        }
    }

    /** Supprime un projet (ses tâches sont conservées, simplement détachées). */
    public boolean delete(long id, long ownerId) throws DataAccessException {
        String sql = "DELETE FROM project WHERE id = ? AND owner_id = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            statement.setLong(2, ownerId);
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Suppression d'un projet impossible", e);
        }
    }

    private Project map(ResultSet rs) throws SQLException {
        return new Project(
                rs.getLong("id"),
                rs.getLong("owner_id"),
                rs.getString("name"),
                rs.getString("description"),
                ProjectStatus.valueOf(rs.getString("status")),
                ProjectColor.valueOf(rs.getString("color")),
                rs.getObject("start_date", LocalDate.class),
                rs.getObject("due_date", LocalDate.class),
                rs.getInt("task_count"),
                rs.getInt("done_count"));
    }
}
