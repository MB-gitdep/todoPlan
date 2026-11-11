package fr.exemple.todoplan.service;

import fr.exemple.todoplan.dao.SettingsDao;
import fr.exemple.todoplan.exception.DataAccessException;
import fr.exemple.todoplan.model.AppSettings;
import fr.exemple.todoplan.model.Asset;
import fr.exemple.todoplan.model.Setting;
import fr.exemple.todoplan.util.Dates;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Point d'accès unique aux réglages de l'application (nom, couleurs, limites...).
 *
 * <p>Les réglages sont gardés en mémoire (un seul instantané immuable) et rechargés depuis la base :
 * immédiatement après chaque modification faite depuis la page de paramétrage, et au plus toutes les
 * 60 secondes sinon (au cas où la base serait modifiée autrement). Si la base est injoignable, on garde
 * le dernier instantané connu (ou les valeurs par défaut) : une panne de base ne casse pas l'affichage.</p>
 */
public final class Settings {

    private static final Logger LOG = Logger.getLogger(Settings.class.getName());
    private static final long REFRESH_MS = 60_000;
    private static final SettingsDao DAO = new SettingsDao();

    private static volatile AppSettings current = AppSettings.defaults();
    private static volatile long loadedAt;

    private Settings() {
    }

    /** Réglages en vigueur (jamais {@code null}). */
    public static AppSettings current() {
        if (System.currentTimeMillis() - loadedAt > REFRESH_MS) {
            refresh();
        }
        return current;
    }

    /** Recharge les réglages depuis la base. Ne lève jamais d'exception. */
    public static synchronized void refresh() {
        try {
            Map<String, String> stored = DAO.loadAll();
            Map<String, Long> assets = DAO.assetVersions();
            AppSettings loaded = AppSettings.of(stored, assets.getOrDefault("logo", 0L),
                    assets.getOrDefault("favicon", 0L));
            current = loaded;
            Dates.setZone(loaded.getZone());
        } catch (DataAccessException e) {
            LOG.log(Level.WARNING, "Réglages non rechargés (on garde les précédents)", e);
        } finally {
            loadedAt = System.currentTimeMillis(); // évite de marteler la base si elle est en panne
        }
    }

    /** Enregistre des réglages déjà validés puis les applique immédiatement. */
    public static void save(Map<Setting, String> values) throws DataAccessException {
        DAO.saveAll(values);
        refresh();
    }

    /** Revient aux valeurs par défaut (les images ne sont pas touchées). */
    public static void resetAll() throws DataAccessException {
        DAO.deleteAll();
        refresh();
    }

    public static Optional<Asset> asset(String name) throws DataAccessException {
        return DAO.findAsset(name);
    }

    public static void saveAsset(String name, String contentType, byte[] data) throws DataAccessException {
        DAO.saveAsset(name, contentType, data);
        refresh();
    }

    public static void deleteAsset(String name) throws DataAccessException {
        DAO.deleteAsset(name);
        refresh();
    }
}
