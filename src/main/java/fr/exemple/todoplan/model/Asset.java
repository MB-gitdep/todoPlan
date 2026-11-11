package fr.exemple.todoplan.model;

/** Image de personnalisation stockée en base (logo ou icône du site). */
public final class Asset {

    private final String contentType;
    private final byte[] data;

    public Asset(String contentType, byte[] data) {
        this.contentType = contentType;
        this.data = data.clone();
    }

    public String getContentType() {
        return contentType;
    }

    public byte[] getData() {
        return data.clone();
    }
}
