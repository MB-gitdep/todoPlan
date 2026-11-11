package fr.exemple.todoplan.service;

/**
 * Reconnaissance du format d'une image d'après son CONTENU (les premiers octets), jamais d'après
 * le nom de fichier ni le type annoncé par le navigateur, que l'utilisateur peut falsifier.
 *
 * <p>Formats acceptés : PNG, JPEG, GIF, WebP, ICO. Le SVG est volontairement refusé : il peut
 * contenir du code actif (script) et n'a pas sa place dans un fichier envoyé par un utilisateur.</p>
 */
public final class ImageTypes {

    private ImageTypes() {
    }

    /** Type MIME de l'image, ou {@code null} si le format n'est pas accepté. */
    public static String detect(byte[] d) {
        if (d == null || d.length < 12) {
            return null;
        }
        if ((d[0] & 0xFF) == 0x89 && d[1] == 'P' && d[2] == 'N' && d[3] == 'G'
                && d[4] == 0x0D && d[5] == 0x0A && d[6] == 0x1A && d[7] == 0x0A) {
            return "image/png";
        }
        if ((d[0] & 0xFF) == 0xFF && (d[1] & 0xFF) == 0xD8 && (d[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        if (d[0] == 'G' && d[1] == 'I' && d[2] == 'F' && d[3] == '8' && (d[4] == '7' || d[4] == '9') && d[5] == 'a') {
            return "image/gif";
        }
        if (d[0] == 'R' && d[1] == 'I' && d[2] == 'F' && d[3] == 'F'
                && d[8] == 'W' && d[9] == 'E' && d[10] == 'B' && d[11] == 'P') {
            return "image/webp";
        }
        if (d[0] == 0 && d[1] == 0 && d[2] == 1 && d[3] == 0 && (d[4] != 0 || d[5] != 0)) {
            return "image/x-icon";
        }
        return null;
    }
}
