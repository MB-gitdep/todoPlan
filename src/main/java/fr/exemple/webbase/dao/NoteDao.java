package fr.exemple.webbase.dao;

import fr.exemple.webbase.db.Database;
import fr.exemple.webbase.exception.DataAccessException;
import fr.exemple.webbase.model.Note;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Accès aux notes.
 *
 * <p><strong>Contrôle d'accès :</strong> chaque requête filtre sur {@code owner_id}.
 * Un utilisateur ne peut donc ni lire ni supprimer la note d'un autre, même s'il
 * devine son identifiant dans l'URL ou le formulaire (faille « IDOR »).</p>
 */
public class NoteDao {

    /** Notes d'un utilisateur, de la plus récente à la plus ancienne. */
    public List<Note> findByOwner(long ownerId) throws DataAccessException {
        String sql = "SELECT id, owner_id, title, content, created_at FROM note "
                + "WHERE owner_id = ? ORDER BY created_at DESC, id DESC";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, ownerId);
            try (ResultSet rs = statement.executeQuery()) {
                List<Note> notes = new ArrayList<>();
                while (rs.next()) {
                    notes.add(new Note(
                            rs.getLong("id"),
                            rs.getLong("owner_id"),
                            rs.getString("title"),
                            rs.getString("content"),
                            rs.getTimestamp("created_at").toInstant()));
                }
                return notes;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Lecture des notes impossible", e);
        }
    }

    /** Nombre de notes d'un utilisateur (sert à plafonner le volume stocké). */
    public int countByOwner(long ownerId) throws DataAccessException {
        String sql = "SELECT count(*) FROM note WHERE owner_id = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, ownerId);
            try (ResultSet rs = statement.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Comptage des notes impossible", e);
        }
    }

    /** Crée une note (titre et contenu doivent déjà être validés). */
    public void create(long ownerId, String title, String content) throws DataAccessException {
        String sql = "INSERT INTO note (owner_id, title, content) VALUES (?, ?, ?)";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, ownerId);
            statement.setString(2, title);
            statement.setString(3, content);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Création d'une note impossible", e);
        }
    }

    /**
     * Supprime une note si elle appartient bien à {@code ownerId}.
     *
     * @return {@code true} si une note a été supprimée, {@code false} sinon
     *         (inexistante ou appartenant à quelqu'un d'autre : on ne distingue pas).
     */
    public boolean delete(long noteId, long ownerId) throws DataAccessException {
        String sql = "DELETE FROM note WHERE id = ? AND owner_id = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, noteId);
            statement.setLong(2, ownerId);
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Suppression d'une note impossible", e);
        }
    }
}
