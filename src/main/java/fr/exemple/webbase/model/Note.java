package fr.exemple.webbase.model;

import fr.exemple.webbase.util.Dates;
import java.time.Instant;

/** Note personnelle d'un utilisateur (objet immuable). */
public final class Note {

    private final long id;
    private final long ownerId;
    private final String title;
    private final String content;
    private final Instant createdAt;

    public Note(long id, long ownerId, String title, String content, Instant createdAt) {
        this.id = id;
        this.ownerId = ownerId;
        this.title = title;
        this.content = content;
        this.createdAt = createdAt;
    }

    public long getId() {
        return id;
    }

    public long getOwnerId() {
        return ownerId;
    }

    public String getTitle() {
        return title;
    }

    public String getContent() {
        return content;
    }

    public String getCreatedAtFormatted() {
        return Dates.format(createdAt);
    }
}
