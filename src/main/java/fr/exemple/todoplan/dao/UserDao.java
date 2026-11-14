package fr.exemple.todoplan.dao;

import fr.exemple.todoplan.db.Database;
import fr.exemple.todoplan.exception.DataAccessException;
import fr.exemple.todoplan.model.Role;
import fr.exemple.todoplan.model.User;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Accès aux comptes utilisateurs.
 *
 * <p><strong>Sécurité :</strong> toutes les requêtes sont des {@link PreparedStatement}
 * avec paramètres ({@code ?}). Aucune valeur n'est jamais concaténée dans le SQL,
 * ce qui supprime le risque d'injection SQL.</p>
 */
public class UserDao {

    private static final String COLUMNS = "id, username, password_hash, role, enabled, created_at";

    /** Cherche un compte par identifiant (déjà normalisé en minuscules). */
    public Optional<User> findByUsername(String username) throws DataAccessException {
        String sql = "SELECT " + COLUMNS + " FROM app_user WHERE username = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Lecture d'un utilisateur impossible", e);
        }
    }

    /** Cherche un compte par identifiant numérique (revalidation d'une session en cours). */
    public Optional<User> findById(long id) throws DataAccessException {
        String sql = "SELECT " + COLUMNS + " FROM app_user WHERE id = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Lecture d'un utilisateur impossible", e);
        }
    }

    /** Liste tous les comptes (page d'administration). */
    public List<User> findAll() throws DataAccessException {
        String sql = "SELECT " + COLUMNS + " FROM app_user ORDER BY username";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            List<User> users = new ArrayList<>();
            while (rs.next()) {
                users.add(map(rs));
            }
            return users;
        } catch (SQLException e) {
            throw new DataAccessException("Lecture de la liste des utilisateurs impossible", e);
        }
    }

    private User map(ResultSet rs) throws SQLException {
        return new User(
                rs.getLong("id"),
                rs.getString("username"),
                rs.getString("password_hash"),
                Role.valueOf(rs.getString("role")),
                rs.getBoolean("enabled"),
                rs.getTimestamp("created_at").toInstant());
    }
}
