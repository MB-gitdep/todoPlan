package fr.exemple.todoplan.security;

import jakarta.servlet.http.HttpSession;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Gestion des jetons anti-CSRF (Cross-Site Request Forgery).
 *
 * <p>Un jeton aléatoire est stocké dans la session et doit être renvoyé dans le
 * champ caché {@value #PARAM} de chaque formulaire POST. Un site tiers ne peut pas
 * le deviner, donc il ne peut pas soumettre de formulaire à la place de l'utilisateur.</p>
 */
public final class CsrfTokens {

    /** Nom de l'attribut de session (et de l'attribut de requête lu par les JSP). */
    public static final String SESSION_ATTR = "csrfToken";
    /** Nom du champ caché des formulaires. */
    public static final String PARAM = "_csrf";

    private static final SecureRandom RANDOM = new SecureRandom();

    private CsrfTokens() {
    }

    /** Retourne le jeton de la session, en le créant au besoin. */
    public static String getOrCreate(HttpSession session) {
        String token = (String) session.getAttribute(SESSION_ATTR);
        if (token == null) {
            token = generate();
            session.setAttribute(SESSION_ATTR, token);
        }
        return token;
    }

    /** Remplace le jeton (à appeler à la connexion pour qu'un ancien jeton devienne inutile). */
    public static void rotate(HttpSession session) {
        session.setAttribute(SESSION_ATTR, generate());
    }

    /** Vérifie en temps constant que le jeton soumis est celui de la session. */
    public static boolean isValid(HttpSession session, String submitted) {
        if (session == null || submitted == null) {
            return false;
        }
        String expected = (String) session.getAttribute(SESSION_ATTR);
        if (expected == null) {
            return false;
        }
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                submitted.getBytes(StandardCharsets.UTF_8));
    }

    private static String generate() {
        byte[] bytes = new byte[32]; // 256 bits d'aléa
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
