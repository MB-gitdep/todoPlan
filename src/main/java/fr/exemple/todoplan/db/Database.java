package fr.exemple.todoplan.db;

import fr.exemple.todoplan.exception.DataAccessException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import javax.sql.DataSource;

/**
 * Point d'accès unique à la base de données.
 *
 * <p>La connexion passe par une ressource JNDI définie côté Tomcat (fichier
 * {@code /etc/tomcat10/Catalina/localhost/todoplan.xml}). Ainsi, l'URL, l'identifiant
 * et surtout le <strong>mot de passe de la base ne figurent jamais dans le code
 * ni dans le WAR</strong>, et Tomcat gère le pool de connexions.</p>
 */
public final class Database {

    private static final Logger LOG = Logger.getLogger(Database.class.getName());
    private static final String JNDI_NAME = "java:comp/env/jdbc/todoplan";

    private static volatile DataSource dataSource;

    private Database() {
    }

    /**
     * Emprunte une connexion au pool. L'appelant DOIT la fermer (try-with-resources) :
     * fermer une connexion du pool la rend au pool, elle n'est pas détruite.
     */
    public static Connection getConnection() throws DataAccessException {
        try {
            return lookup().getConnection();
        } catch (SQLException e) {
            throw new DataAccessException("Impossible d'obtenir une connexion à la base", e);
        }
    }

    /** Test de disponibilité utilisé par /health et au démarrage. Ne lève jamais d'exception. */
    public static boolean isAvailable() {
        try (Connection connection = getConnection()) {
            return connection.isValid(2);
        } catch (DataAccessException | SQLException e) {
            LOG.log(Level.WARNING, "Base de données indisponible", e);
            return false;
        }
    }

    /** Recherche JNDI paresseuse, une seule fois (double-checked locking sur champ volatile). */
    private static DataSource lookup() throws DataAccessException {
        DataSource ds = dataSource;
        if (ds == null) {
            synchronized (Database.class) {
                ds = dataSource;
                if (ds == null) {
                    try {
                        ds = (DataSource) new InitialContext().lookup(JNDI_NAME);
                    } catch (NamingException e) {
                        throw new DataAccessException("Ressource JNDI introuvable : " + JNDI_NAME, e);
                    }
                    dataSource = ds;
                }
            }
        }
        return ds;
    }
}
