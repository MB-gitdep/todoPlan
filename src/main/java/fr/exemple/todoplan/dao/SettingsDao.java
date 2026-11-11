package fr.exemple.todoplan.dao;

import fr.exemple.todoplan.db.Database;
import fr.exemple.todoplan.exception.DataAccessException;
import fr.exemple.todoplan.model.Asset;
import fr.exemple.todoplan.model.Setting;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Accès aux réglages de l'application et aux images de personnalisation (logo, icône).
 * Requêtes paramétrées uniquement ; les écritures de réglages sont groupées dans une transaction
 * (tout est enregistré, ou rien).
 */
public class SettingsDao {

    /** Réglages enregistrés (clé → valeur brute) ; les réglages jamais modifiés sont absents. */
    public Map<String, String> loadAll() throws DataAccessException {
        String sql = "SELECT setting_key, setting_value FROM app_setting";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            Map<String, String> stored = new HashMap<>();
            while (rs.next()) {
                stored.put(rs.getString(1), rs.getString(2));
            }
            return stored;
        } catch (SQLException e) {
            throw new DataAccessException("Lecture des réglages impossible", e);
        }
    }

    /** Enregistre (ou remplace) plusieurs réglages dans une même transaction. */
    public void saveAll(Map<Setting, String> values) throws DataAccessException {
        String sql = "INSERT INTO app_setting (setting_key, setting_value, updated_at) VALUES (?, ?, now()) "
                + "ON CONFLICT (setting_key) DO UPDATE SET setting_value = EXCLUDED.setting_value, updated_at = now()";
        try (Connection connection = Database.getConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                for (Map.Entry<Setting, String> entry : values.entrySet()) {
                    statement.setString(1, entry.getKey().getKey());
                    statement.setString(2, entry.getValue());
                    statement.addBatch();
                }
                statement.executeBatch();
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true); // la connexion retourne au pool dans son état normal
            }
        } catch (SQLException e) {
            throw new DataAccessException("Enregistrement des réglages impossible", e);
        }
    }

    /** Supprime tous les réglages enregistrés : l'application revient à ses valeurs par défaut. */
    public void deleteAll() throws DataAccessException {
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement("DELETE FROM app_setting")) {
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Réinitialisation des réglages impossible", e);
        }
    }

    /** Date de mise à jour (en millisecondes) de chaque image présente : nom → version. */
    public Map<String, Long> assetVersions() throws DataAccessException {
        String sql = "SELECT name, updated_at FROM app_asset";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            Map<String, Long> versions = new HashMap<>();
            while (rs.next()) {
                Timestamp updated = rs.getTimestamp(2);
                versions.put(rs.getString(1), Math.max(updated.getTime(), 1L));
            }
            return versions;
        } catch (SQLException e) {
            throw new DataAccessException("Lecture des images impossible", e);
        }
    }

    public Optional<Asset> findAsset(String name) throws DataAccessException {
        String sql = "SELECT content_type, data FROM app_asset WHERE name = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, name);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(new Asset(rs.getString(1), rs.getBytes(2))) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Lecture d'une image impossible", e);
        }
    }

    /** Enregistre (ou remplace) une image ; {@code name} vaut « logo » ou « favicon » (contrainte SQL). */
    public void saveAsset(String name, String contentType, byte[] data) throws DataAccessException {
        String sql = "INSERT INTO app_asset (name, content_type, data, updated_at) VALUES (?, ?, ?, now()) "
                + "ON CONFLICT (name) DO UPDATE SET content_type = EXCLUDED.content_type, "
                + "data = EXCLUDED.data, updated_at = now()";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, name);
            statement.setString(2, contentType);
            statement.setBytes(3, data);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Enregistrement d'une image impossible", e);
        }
    }

    public void deleteAsset(String name) throws DataAccessException {
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement("DELETE FROM app_asset WHERE name = ?")) {
            statement.setString(1, name);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Suppression d'une image impossible", e);
        }
    }
}
