package fr.exemple.todoplan.model;

import fr.exemple.todoplan.exception.ValidationException;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.util.EnumMap;
import java.util.Map;
import java.util.zip.CRC32;

/**
 * Instantané immuable des réglages de l'application : chaque réglage a toujours une valeur valide
 * (celle enregistrée si elle est correcte, sinon la valeur par défaut).
 *
 * <p>Exposé aux pages sous le nom {@code app} : {@code ${app.name}}, {@code ${app.logoPresent}}...</p>
 */
public final class AppSettings {

    private final Map<Setting, String> values;
    private final long logoVersion;
    private final long faviconVersion;
    private final String version;

    private AppSettings(Map<Setting, String> values, long logoVersion, long faviconVersion) {
        this.values = values;
        this.logoVersion = logoVersion;
        this.faviconVersion = faviconVersion;
        this.version = computeVersion(values, logoVersion, faviconVersion);
    }

    /** Réglages d'usine (aucune personnalisation, aucune image). */
    public static AppSettings defaults() {
        return of(Map.of(), 0, 0);
    }

    /**
     * Construit l'instantané à partir des valeurs stockées (clé → valeur) ; une valeur absente ou
     * invalide est remplacée par la valeur par défaut.
     *
     * @param logoVersion    date de mise à jour du logo (0 = pas de logo)
     * @param faviconVersion date de mise à jour de l'icône (0 = pas d'icône personnalisée)
     */
    public static AppSettings of(Map<String, String> stored, long logoVersion, long faviconVersion) {
        Map<Setting, String> values = new EnumMap<>(Setting.class);
        for (Setting setting : Setting.values()) {
            String raw = stored.get(setting.getKey());
            String value = setting.getDefaultValue();
            if (raw != null) {
                try {
                    value = setting.validate(raw);
                } catch (ValidationException e) {
                    // valeur corrompue en base : on garde la valeur par défaut
                }
            }
            values.put(setting, value);
        }
        return new AppSettings(values, logoVersion, faviconVersion);
    }

    public String getValue(Setting setting) {
        return values.get(setting);
    }

    /** Valeurs sous forme de table clé → valeur (pour préremplir le formulaire de paramétrage). */
    public Map<String, String> asFormValues() {
        Map<String, String> form = new java.util.LinkedHashMap<>();
        values.forEach((setting, value) -> form.put(setting.getKey(), value));
        return form;
    }

    public String getName() {
        return values.get(Setting.APP_NAME);
    }

    public String getLoginMessage() {
        return values.get(Setting.LOGIN_MESSAGE);
    }

    public String getFooterText() {
        return values.get(Setting.FOOTER_TEXT);
    }

    public boolean isHelpIcons() {
        return "true".equals(values.get(Setting.HELP_ICONS));
    }

    /** Valeur de {@code color-scheme} : « dark » ou « light ». */
    public String getColorScheme() {
        return values.get(Setting.THEME_MODE);
    }

    public String getThemeFont() {
        return values.get(Setting.THEME_FONT);
    }

    public int getThemeRadius() {
        return Integer.parseInt(values.get(Setting.THEME_RADIUS));
    }

    public String getAgendaView() {
        return values.get(Setting.AGENDA_VIEW);
    }

    public int getDueSoonDays() {
        return Integer.parseInt(values.get(Setting.DUE_SOON_DAYS));
    }

    public ZoneId getZone() {
        return ZoneId.of(values.get(Setting.TIMEZONE));
    }

    public int getLimitProjects() {
        return Integer.parseInt(values.get(Setting.LIMIT_PROJECTS));
    }

    public int getLimitTasks() {
        return Integer.parseInt(values.get(Setting.LIMIT_TASKS));
    }

    public int getLimitSteps() {
        return Integer.parseInt(values.get(Setting.LIMIT_STEPS));
    }

    public int getMaxAttempts() {
        return Integer.parseInt(values.get(Setting.MAX_ATTEMPTS));
    }

    public int getLockMinutes() {
        return Integer.parseInt(values.get(Setting.LOCK_MINUTES));
    }

    public int getSessionMinutes() {
        return Integer.parseInt(values.get(Setting.SESSION_MINUTES));
    }

    /** Vrai si un logo personnalisé a été téléversé. */
    public boolean isLogoPresent() {
        return logoVersion > 0;
    }

    public boolean isFaviconPresent() {
        return faviconVersion > 0;
    }

    public long getLogoVersion() {
        return logoVersion;
    }

    public long getFaviconVersion() {
        return faviconVersion;
    }

    /** Empreinte de tous les réglages : change dès qu'un réglage change (sert à renouveler le cache du navigateur). */
    public String getVersion() {
        return version;
    }

    private static String computeVersion(Map<Setting, String> values, long logoVersion, long faviconVersion) {
        CRC32 crc = new CRC32();
        values.forEach((setting, value) ->
                crc.update((setting.getKey() + "=" + value + "\n").getBytes(StandardCharsets.UTF_8)));
        crc.update(("logo=" + logoVersion + ";favicon=" + faviconVersion).getBytes(StandardCharsets.UTF_8));
        return Long.toHexString(crc.getValue());
    }
}
