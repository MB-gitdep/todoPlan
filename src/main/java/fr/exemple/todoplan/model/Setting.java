package fr.exemple.todoplan.model;

import fr.exemple.todoplan.exception.ValidationException;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Catalogue de TOUS les réglages modifiables depuis la page /admin/settings.
 *
 * <p>Chaque réglage décrit sa clé de stockage, son groupe d'affichage, son libellé, son texte d'aide
 * (affiché dans l'infobulle « ? »), son type, sa valeur par défaut et ses bornes. La page de
 * paramétrage est construite automatiquement depuis ce catalogue : ajouter un réglage ici suffit
 * pour qu'il apparaisse dans le formulaire, avec son aide et sa validation.</p>
 *
 * <p><strong>Sécurité :</strong> toute valeur passe par {@link #validate(String)} avant d'être stockée
 * ET de nouveau quand elle est relue. Les couleurs, polices et tailles injectées dans la feuille de
 * style viennent donc toujours de formats stricts ou de listes fermées, jamais d'un texte libre.</p>
 */
public enum Setting {

    // ---- Identité -----------------------------------------------------------------------
    APP_NAME("app.name", Group.IDENTITY, "Nom de l'application",
            "Nom affiché dans l'en-tête, le titre des pages, la page de connexion et le pied de page.",
            Type.TEXT, "todoPlan", 1, 40),
    LOGIN_MESSAGE("login.message", Group.IDENTITY, "Message d'accueil",
            "Court texte affiché sous le titre de la page de connexion (laisser vide pour ne rien afficher).",
            Type.TEXT, "", 0, 200),
    FOOTER_TEXT("footer.text", Group.IDENTITY, "Texte du pied de page",
            "Texte affiché en bas de chaque page, avant le numéro de version (laisser vide pour ne rien afficher).",
            Type.TEXT, "", 0, 200),
    HELP_ICONS("ui.helpIcons", Group.IDENTITY, "Icônes d'aide (?)",
            "Affiche les petites icônes « ? » qui expliquent chaque champ. Décochez pour les masquer partout "
                    + "(la documentation complète reste disponible dans le menu Aide).",
            Type.BOOL, "true", 0, 0),

    // ---- Apparence ----------------------------------------------------------------------
    THEME_MODE("theme.mode", Group.APPEARANCE, "Mode",
            "Indique au navigateur si le thème est sombre ou clair (barres de défilement, champs de formulaire). "
                    + "À accorder avec les couleurs choisies ; les préréglages le font automatiquement.",
            Type.CHOICE, "dark", 0, 0, Option.of("dark", "Sombre"), Option.of("light", "Clair")),
    THEME_FONT("theme.font", Group.APPEARANCE, "Police",
            "Famille de caractères du site. Les polices proposées sont celles déjà installées sur les appareils : "
                    + "aucun téléchargement externe.",
            Type.CHOICE, "system", 0, 0,
            Option.of("system", "Système (par défaut)"), Option.of("humanist", "Humaniste"),
            Option.of("serif", "Avec empattements"), Option.of("mono", "Chasse fixe")),
    THEME_RADIUS("theme.radius", Group.APPEARANCE, "Arrondi des coins (px)",
            "Rayon des coins des cartes et des blocs : 0 = coins droits, 24 = très arrondis.",
            Type.INT, "10", 0, 24),

    // ---- Couleurs (dans cet ordre : celui des préréglages) -----------------------------
    COLOR_BG("color.bg", Group.COLORS, "Fond de page", "Couleur de fond principale du site.",
            Type.COLOR, "#0a1128", 0, 0),
    COLOR_BG_SOFT("color.bgSoft", Group.COLORS, "Fond des champs", "Fond des champs de saisie et des cases de l'agenda.",
            Type.COLOR, "#0e1836", 0, 0),
    COLOR_CARD("color.card", Group.COLORS, "Cartes", "Fond des cartes, de la barre du haut et des tableaux.",
            Type.COLOR, "#121d40", 0, 0),
    COLOR_CARD_HOVER("color.cardHover", Group.COLORS, "Cartes survolées", "Fond d'une carte ou d'un bouton au survol.",
            Type.COLOR, "#18264f", 0, 0),
    COLOR_BORDER("color.border", Group.COLORS, "Bordures", "Couleur des traits et contours.",
            Type.COLOR, "#25365f", 0, 0),
    COLOR_FG("color.fg", Group.COLORS, "Texte", "Couleur du texte principal.",
            Type.COLOR, "#e8ecf8", 0, 0),
    COLOR_MUTED("color.muted", Group.COLORS, "Texte secondaire", "Couleur des textes discrets (dates, légendes).",
            Type.COLOR, "#94a0c4", 0, 0),
    COLOR_ACCENT("color.accent", Group.COLORS, "Accent 1", "Première couleur du dégradé (boutons, nom du site, barres d'avancement).",
            Type.COLOR, "#22d3ee", 0, 0),
    COLOR_ACCENT2("color.accent2", Group.COLORS, "Accent 2", "Couleur centrale du dégradé.",
            Type.COLOR, "#6366f1", 0, 0),
    COLOR_ACCENT3("color.accent3", Group.COLORS, "Accent 3", "Dernière couleur du dégradé.",
            Type.COLOR, "#ec4899", 0, 0),
    COLOR_ON_ACCENT("color.onAccent", Group.COLORS, "Texte sur boutons",
            "Couleur du texte à l'intérieur des boutons colorés : choisir une teinte très contrastée avec le dégradé.",
            Type.COLOR, "#04122b", 0, 0),
    COLOR_LINK("color.link", Group.COLORS, "Liens", "Couleur des liens.",
            Type.COLOR, "#7dd3fc", 0, 0),
    COLOR_DANGER("color.danger", Group.COLORS, "Danger", "Retards, erreurs et boutons de suppression.",
            Type.COLOR, "#f87171", 0, 0),
    COLOR_WARNING("color.warning", Group.COLORS, "Avertissement", "Priorité haute et tâches bloquées.",
            Type.COLOR, "#fbbf24", 0, 0),
    COLOR_SUCCESS("color.success", Group.COLORS, "Succès", "Tâches terminées.",
            Type.COLOR, "#34d399", 0, 0),
    COLOR_INFO("color.info", Group.COLORS, "Information", "Tâches en cours.",
            Type.COLOR, "#60a5fa", 0, 0),

    // ---- Agenda et affichage ------------------------------------------------------------
    AGENDA_VIEW("agenda.defaultView", Group.DISPLAY, "Vue par défaut de l'agenda",
            "Vue affichée à l'ouverture de l'agenda : le mois entier ou la semaine en cours.",
            Type.CHOICE, "month", 0, 0, Option.of("month", "Mois"), Option.of("week", "Semaine")),
    DUE_SOON_DAYS("tasks.dueSoonDays", Group.DISPLAY, "Échéances proches (jours)",
            "Nombre de jours pris en compte dans le bloc « À échéance » du tableau de bord.",
            Type.INT, "14", 1, 60),
    TIMEZONE("app.timezone", Group.DISPLAY, "Fuseau horaire",
            "Sert à déterminer « aujourd'hui » (retards, agenda). Nom du fuseau, par exemple Europe/Paris ou America/Montreal.",
            Type.TIMEZONE, "Europe/Paris", 0, 0),

    // ---- Limites ------------------------------------------------------------------------
    LIMIT_PROJECTS("limit.projects", Group.LIMITS, "Projets par utilisateur",
            "Nombre maximal de projets qu'un utilisateur peut créer (protège la base contre les abus).",
            Type.INT, "100", 1, 1000),
    LIMIT_TASKS("limit.tasks", Group.LIMITS, "Tâches par utilisateur",
            "Nombre maximal de tâches par utilisateur.",
            Type.INT, "2000", 1, 20000),
    LIMIT_STEPS("limit.steps", Group.LIMITS, "Étapes par tâche",
            "Nombre maximal d'étapes dans une même tâche.",
            Type.INT, "50", 1, 200),

    // ---- Sécurité -----------------------------------------------------------------------
    MAX_ATTEMPTS("security.maxAttempts", Group.SECURITY, "Tentatives de connexion avant blocage",
            "Après ce nombre d'échecs (même adresse et même identifiant), la connexion est bloquée temporairement.",
            Type.INT, "5", 3, 20),
    LOCK_MINUTES("security.lockMinutes", Group.SECURITY, "Durée du blocage (minutes)",
            "Durée pendant laquelle les échecs sont comptés et la connexion refusée une fois le seuil atteint.",
            Type.INT, "15", 1, 1440),
    SESSION_MINUTES("session.timeoutMinutes", Group.SECURITY, "Expiration de session (minutes)",
            "Durée d'inactivité après laquelle un utilisateur est déconnecté. S'applique aux prochaines connexions.",
            Type.INT, "30", 5, 1440);

    /** Groupes d'affichage de la page de paramétrage. */
    public enum Group {
        IDENTITY("Identité"),
        APPEARANCE("Apparence"),
        COLORS("Couleurs"),
        DISPLAY("Agenda et affichage"),
        LIMITS("Limites"),
        SECURITY("Sécurité");

        private final String label;

        Group(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    /** Type de champ (détermine le contrôle HTML et la validation). */
    public enum Type { TEXT, COLOR, INT, CHOICE, BOOL, TIMEZONE }

    /** Choix proposé pour un réglage de type CHOICE. */
    public static final class Option {
        private final String value;
        private final String label;

        private Option(String value, String label) {
            this.value = value;
            this.label = label;
        }

        static Option of(String value, String label) {
            return new Option(value, label);
        }

        public String getValue() {
            return value;
        }

        public String getLabel() {
            return label;
        }
    }

    private static final Pattern COLOR_FORMAT = Pattern.compile("^#[0-9a-fA-F]{6}$");

    private final String key;
    private final Group group;
    private final String label;
    private final String help;
    private final Type type;
    private final String defaultValue;
    private final int min;
    private final int max;
    private final List<Option> options;

    Setting(String key, Group group, String label, String help, Type type, String defaultValue,
            int min, int max, Option... options) {
        this.key = key;
        this.group = group;
        this.label = label;
        this.help = help;
        this.type = type;
        this.defaultValue = defaultValue;
        this.min = min;
        this.max = max;
        this.options = List.of(options);
    }

    public String getKey() {
        return key;
    }

    public Group getGroup() {
        return group;
    }

    public String getLabel() {
        return label;
    }

    public String getHelp() {
        return help;
    }

    public Type getType() {
        return type;
    }

    public String getDefaultValue() {
        return defaultValue;
    }

    public int getMin() {
        return min;
    }

    public int getMax() {
        return max;
    }

    public List<Option> getOptions() {
        return options;
    }

    /** Nom du champ de formulaire : {@code s.<clé>}. */
    public String getInputName() {
        return "s." + key;
    }

    /**
     * Valide et normalise une saisie.
     *
     * @return la valeur à stocker (espaces retirés, couleurs en minuscules, booléens en true/false)
     * @throws ValidationException avec un message destiné à l'utilisateur
     */
    public String validate(String raw) throws ValidationException {
        String value = raw == null ? "" : raw.strip();
        if (type == Type.TEXT) {
            if (value.length() < min) {
                throw new ValidationException("« " + label + " » est obligatoire.");
            }
            if (value.length() > max) {
                throw new ValidationException("« " + label + " » ne doit pas dépasser " + max + " caractères.");
            }
            if (value.chars().anyMatch(Character::isISOControl)) {
                throw new ValidationException("« " + label + " » contient des caractères non autorisés.");
            }
            return value;
        }
        if (type == Type.COLOR) {
            if (!COLOR_FORMAT.matcher(value).matches()) {
                throw new ValidationException("« " + label + " » : couleur invalide (format attendu : #rrggbb).");
            }
            return value.toLowerCase(Locale.ROOT);
        }
        if (type == Type.INT) {
            try {
                int number = Integer.parseInt(value);
                if (number >= min && number <= max) {
                    return Integer.toString(number);
                }
            } catch (NumberFormatException e) {
                // tombe dans le message ci-dessous
            }
            throw new ValidationException("« " + label + " » doit être un nombre entier entre " + min + " et " + max + ".");
        }
        if (type == Type.CHOICE) {
            for (Option option : options) {
                if (option.getValue().equals(value)) {
                    return value;
                }
            }
            throw new ValidationException("« " + label + " » : valeur non proposée.");
        }
        if (type == Type.BOOL) {
            return "true".equals(value) ? "true" : "false";
        }
        // TIMEZONE : seuls les fuseaux connus de Java sont acceptés
        if (!ZoneId.getAvailableZoneIds().contains(value)) {
            throw new ValidationException("« " + label + " » : fuseau horaire inconnu (exemple : Europe/Paris).");
        }
        return value;
    }

    /** Retrouve un réglage par sa clé, ou {@code null}. */
    public static Setting byKey(String key) {
        for (Setting setting : values()) {
            if (setting.key.equals(key)) {
                return setting;
            }
        }
        return null;
    }

    /** Réglages de type couleur, dans l'ordre de déclaration (celui des préréglages). */
    public static List<Setting> colorSettings() {
        List<Setting> colors = new ArrayList<>();
        for (Setting setting : values()) {
            if (setting.type == Type.COLOR) {
                colors.add(setting);
            }
        }
        return colors;
    }

    /** Réglages regroupés par groupe, dans l'ordre d'affichage. */
    public static Map<Group, List<Setting>> grouped() {
        Map<Group, List<Setting>> groups = new LinkedHashMap<>();
        for (Group group : Group.values()) {
            groups.put(group, new ArrayList<>());
        }
        for (Setting setting : values()) {
            groups.get(setting.group).add(setting);
        }
        return groups;
    }
}
