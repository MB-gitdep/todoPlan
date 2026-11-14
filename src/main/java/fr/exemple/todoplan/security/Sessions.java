package fr.exemple.todoplan.security;

import fr.exemple.todoplan.model.SessionUser;
import fr.exemple.todoplan.service.Settings;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/**
 * Accès centralisé à l'utilisateur connecté (stocké dans la session HTTP).
 */
public final class Sessions {

    public static final String USER_ATTR = "authUser";
    /** Instant (ms) de la dernière vérification du compte en base (voir AuthFilter). */
    public static final String CHECKED_ATTR = "authCheckedAt";

    private Sessions() {
    }

    /** Utilisateur connecté, ou {@code null}. Ne crée jamais de session. */
    public static SessionUser current(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return session == null ? null : (SessionUser) session.getAttribute(USER_ATTR);
    }

    /**
     * Ouvre la session authentifiée.
     *
     * <p>{@code changeSessionId()} change l'identifiant de session au moment de la
     * connexion : cela empêche la « fixation de session » (un attaquant qui aurait
     * imposé un identifiant connu à la victime ne pourrait pas s'en servir).</p>
     */
    public static void login(HttpServletRequest request, SessionUser user) {
        HttpSession session = request.getSession(true);
        request.changeSessionId();
        CsrfTokens.rotate(session);
        // Durée d'inactivité réglable (Paramètres > Sécurité), appliquée à cette nouvelle session
        session.setMaxInactiveInterval(Settings.current().getSessionMinutes() * 60);
        session.setAttribute(USER_ATTR, user);
        session.setAttribute(CHECKED_ATTR, System.currentTimeMillis());
    }

    /** Détruit la session (déconnexion). */
    public static void logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
    }
}
