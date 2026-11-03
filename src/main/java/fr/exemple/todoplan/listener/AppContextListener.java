package fr.exemple.todoplan.listener;

import fr.exemple.todoplan.db.Database;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Initialisation et arrêt de l'application : lecture de la version, contrôle de la base.
 *
 * <p>Un problème de base de données au démarrage est journalisé en avertissement mais
 * n'empêche pas l'application de démarrer : /health renverra 503 jusqu'au rétablissement.</p>
 */
@WebListener
public class AppContextListener implements ServletContextListener {

    private static final Logger LOG = Logger.getLogger(AppContextListener.class.getName());

    @Override
    public void contextInitialized(ServletContextEvent event) {
        ServletContext context = event.getServletContext();
        String version = readVersion();
        // Exposé aux JSP via ${applicationScope.appVersion}
        context.setAttribute("appVersion", version);
        LOG.info("todoPlan " + version + " démarre (contexte " + context.getContextPath() + ")");

        if (Database.isAvailable()) {
            LOG.info("Connexion à la base de données : OK");
        } else {
            LOG.warning("Base de données inaccessible au démarrage : vérifier todoplan.xml et PostgreSQL");
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        LOG.info("todoPlan s'arrête");
    }

    /** Lit la version filtrée par Maven dans app.properties ; "inconnue" en cas de problème. */
    private String readVersion() {
        try (InputStream in = getClass().getResourceAsStream("/app.properties")) {
            if (in == null) {
                return "inconnue";
            }
            Properties properties = new Properties();
            properties.load(in);
            return properties.getProperty("app.version", "inconnue");
        } catch (IOException e) {
            LOG.log(Level.WARNING, "Lecture de app.properties impossible", e);
            return "inconnue";
        }
    }
}
