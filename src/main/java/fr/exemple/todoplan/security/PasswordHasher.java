package fr.exemple.todoplan.security;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Hachage et vérification des mots de passe (PBKDF2-HMAC-SHA256, sel aléatoire).
 *
 * <p>Format stocké : {@code pbkdf2_sha256$itérations$sel_base64$empreinte_base64}.
 * Le nombre d'itérations est enregistré avec l'empreinte : on peut l'augmenter
 * plus tard sans invalider les anciens mots de passe.</p>
 *
 * <p>Cette classe sert aussi d'outil en ligne de commande : le script
 * {@code scripts/create-user.sh} lui envoie le mot de passe sur l'entrée standard
 * (jamais en argument, car les arguments sont visibles dans {@code ps}).</p>
 */
public final class PasswordHasher {

    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final String PREFIX = "pbkdf2_sha256";
    /** Valeur recommandée par l'OWASP pour PBKDF2-HMAC-SHA256 (2023). */
    private static final int ITERATIONS = 210_000;
    private static final int SALT_BYTES = 16;
    private static final int KEY_BITS = 256;
    private static final SecureRandom RANDOM = new SecureRandom();

    /**
     * Empreinte factice : on la vérifie quand l'identifiant n'existe pas, afin que
     * la durée de réponse soit la même qu'avec un identifiant valide (on évite ainsi
     * de révéler quels comptes existent par analyse du temps de réponse).
     * Doit rester déclarée APRÈS {@link #RANDOM}.
     */
    public static final String DUMMY_HASH = hash("mot-de-passe-factice".toCharArray());

    private PasswordHasher() {
    }

    /** Calcule l'empreinte d'un mot de passe avec un sel neuf. */
    public static String hash(char[] password) {
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        byte[] key = derive(password, salt, ITERATIONS, KEY_BITS);
        return PREFIX + "$" + ITERATIONS + "$" + encode(salt) + "$" + encode(key);
    }

    /**
     * Vérifie un mot de passe par rapport à une empreinte stockée.
     *
     * @return {@code true} uniquement si le mot de passe correspond ; tout format
     *         invalide renvoie {@code false} (jamais d'exception).
     */
    public static boolean verify(char[] password, String stored) {
        if (password == null || stored == null) {
            return false;
        }
        String[] parts = stored.split("\\$");
        if (parts.length != 4 || !PREFIX.equals(parts[0])) {
            return false;
        }
        try {
            int iterations = Integer.parseInt(parts[1]);
            // Bornes de sécurité : évite une empreinte corrompue qui ferait boucler le serveur
            if (iterations < 1_000 || iterations > 5_000_000) {
                return false;
            }
            byte[] salt = Base64.getDecoder().decode(parts[2]);
            byte[] expected = Base64.getDecoder().decode(parts[3]);
            byte[] actual = derive(password, salt, iterations, expected.length * 8);
            // Comparaison en temps constant (évite les attaques par mesure du temps)
            return MessageDigest.isEqual(expected, actual);
        } catch (IllegalArgumentException e) {
            // NumberFormatException et Base64 invalide héritent d'IllegalArgumentException
            return false;
        }
    }

    private static byte[] derive(char[] password, byte[] salt, int iterations, int keyBits) {
        PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, keyBits);
        try {
            return SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            // L'algorithme fait partie du JDK : une erreur ici est un défaut d'installation
            throw new IllegalStateException("Algorithme de hachage indisponible : " + ALGORITHM, e);
        } finally {
            spec.clearPassword();
        }
    }

    private static String encode(byte[] data) {
        return Base64.getEncoder().encodeToString(data);
    }

    /** Point d'entrée CLI : lit un mot de passe sur stdin, affiche son empreinte. */
    public static void main(String[] args) throws IOException {
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        String line = in.readLine();
        if (line == null || line.isEmpty()) {
            System.err.println("Mot de passe vide : abandon.");
            System.exit(1);
        }
        System.out.println(hash(line.toCharArray()));
    }
}
