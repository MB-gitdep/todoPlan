package fr.exemple.todoplan.model;

import fr.exemple.todoplan.util.Dates;
import java.time.Instant;

/**
 * Compte utilisateur tel que stocké en base (objet immuable).
 *
 * <p>Classe à getters (et non {@code record}) car le langage d'expression des JSP
 * lit les propriétés via {@code getXxx()}.</p>
 */
public final class User {

    private final long id;
    private final String username;
    private final String passwordHash;
    private final Role role;
    private final boolean enabled;
    private final Instant createdAt;

    public User(long id, String username, String passwordHash, Role role, boolean enabled, Instant createdAt) {
        this.id = id;
        this.username = username;
        this.passwordHash = passwordHash;
        this.role = role;
        this.enabled = enabled;
        this.createdAt = createdAt;
    }

    public long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    /** Empreinte du mot de passe : à ne JAMAIS afficher ni journaliser. */
    public String getPasswordHash() {
        return passwordHash;
    }

    public Role getRole() {
        return role;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public String getCreatedAtFormatted() {
        return Dates.format(createdAt);
    }
}
