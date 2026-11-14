package fr.exemple.todoplan.security;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/**
 * Limiteur de tentatives de connexion (protection contre la force brute).
 *
 * <p>On compte les échecs par clé (ici « adresse IP | identifiant ») sur une
 * fenêtre glissante. Au-delà du seuil, la clé est bloquée jusqu'à ce que les
 * échecs les plus anciens sortent de la fenêtre.</p>
 *
 * <p>Limite connue : l'état est en mémoire (perdu au redémarrage, non partagé entre
 * plusieurs instances Tomcat). Suffisant pour une instance unique.</p>
 */
public final class LoginAttemptTracker {

    /** Plafond de clés suivies, pour qu'un attaquant ne puisse pas saturer la mémoire. */
    private static final int MAX_KEYS = 10_000;

    // volatile : le réglage peut changer à tout moment depuis la page de paramétrage
    private volatile int maxAttempts;
    private volatile long windowMillis;
    private final LongSupplier clock;
    private final Map<String, Deque<Long>> failures = new ConcurrentHashMap<>();

    public LoginAttemptTracker(int maxAttempts, Duration window) {
        this(maxAttempts, window.toMillis(), System::currentTimeMillis);
    }

    /** Constructeur de test : permet d'injecter une horloge factice. */
    LoginAttemptTracker(int maxAttempts, long windowMillis, LongSupplier clock) {
        this.maxAttempts = maxAttempts;
        this.windowMillis = windowMillis;
        this.clock = clock;
    }

    /** Applique de nouveaux seuils (réglages « sécurité ») sans perdre l'historique en cours. */
    public void configure(int newMaxAttempts, Duration newWindow) {
        this.maxAttempts = newMaxAttempts;
        this.windowMillis = newWindow.toMillis();
    }

    /** Vrai si la clé a atteint le nombre maximal d'échecs dans la fenêtre. */
    public boolean isBlocked(String key) {
        return isBlocked(key, maxAttempts);
    }

    /**
     * Vrai si la clé a atteint {@code limit} échecs dans la fenêtre. Permet d'appliquer un seuil plus
     * large à des clés plus générales (toute une adresse IP, tout un identifiant).
     */
    public boolean isBlocked(String key, int limit) {
        Deque<Long> deque = failures.get(key);
        if (deque == null) {
            return false;
        }
        synchronized (deque) {
            purge(deque, clock.getAsLong());
            return deque.size() >= limit;
        }
    }

    /** Enregistre un échec de connexion. */
    public void recordFailure(String key) {
        long now = clock.getAsLong();
        if (failures.size() > MAX_KEYS) {
            purgeAll(now);
        }
        Deque<Long> deque = failures.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (deque) {
            purge(deque, now);
            deque.addLast(now);
        }
    }

    /** Efface l'historique d'une clé (après une connexion réussie). */
    public void reset(String key) {
        failures.remove(key);
    }

    /** Retire les échecs sortis de la fenêtre (ils sont triés du plus ancien au plus récent). */
    private void purge(Deque<Long> deque, long now) {
        while (!deque.isEmpty() && now - deque.peekFirst() > windowMillis) {
            deque.removeFirst();
        }
    }

    private void purgeAll(long now) {
        failures.entrySet().removeIf(entry -> {
            synchronized (entry.getValue()) {
                purge(entry.getValue(), now);
                return entry.getValue().isEmpty();
            }
        });
    }
}
