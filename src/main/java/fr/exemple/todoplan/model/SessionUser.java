package fr.exemple.todoplan.model;

import java.io.Serializable;

/**
 * Version minimale de l'utilisateur gardée en session.
 *
 * <p>On n'y met volontairement ni l'empreinte du mot de passe, ni rien de sensible :
 * les sessions peuvent être sérialisées sur disque par Tomcat au redémarrage.</p>
 */
public final class SessionUser implements Serializable {

    private static final long serialVersionUID = 1L;

    private final long id;
    private final String username;
    private final Role role;

    public SessionUser(long id, String username, Role role) {
        this.id = id;
        this.username = username;
        this.role = role;
    }

    public static SessionUser from(User user) {
        return new SessionUser(user.getId(), user.getUsername(), user.getRole());
    }

    public long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public Role getRole() {
        return role;
    }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }
}
