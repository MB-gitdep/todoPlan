package fr.exemple.todoplan.service;

import fr.exemple.todoplan.model.AppSettings;
import fr.exemple.todoplan.model.Setting;
import java.util.Map;

/**
 * Génère la feuille de style du thème (couleurs, police, arrondis) à partir des réglages.
 *
 * <p>Le site interdit les styles « inline » (politique de sécurité) : le thème est donc servi comme
 * un vrai fichier CSS ({@code /theme.css}). Les valeurs viennent exclusivement de formats validés
 * (couleurs #rrggbb, nombres) ou de listes fermées (polices) : aucune injection de CSS n'est possible.</p>
 */
public final class ThemeCss {

    /** Polices proposées : uniquement des polices déjà présentes sur les appareils. */
    private static final Map<String, String> FONTS = Map.of(
            "system", "system-ui, -apple-system, \"Segoe UI\", Roboto, \"Helvetica Neue\", Arial, sans-serif",
            "humanist", "\"Trebuchet MS\", \"Segoe UI\", Candara, \"Gill Sans\", sans-serif",
            "serif", "Georgia, Cambria, \"Times New Roman\", serif",
            "mono", "ui-monospace, SFMono-Regular, Menlo, Consolas, monospace");

    private ThemeCss() {
    }

    /** Contenu du fichier {@code theme.css}. */
    public static String build(AppSettings settings) {
        StringBuilder css = new StringBuilder(1200);
        css.append("/* Thème généré depuis les réglages (Paramètres > Apparence) */\n:root {\n");
        css.append("  color-scheme: ").append(settings.getColorScheme()).append(";\n");
        variable(css, "bg", settings.getValue(Setting.COLOR_BG));
        variable(css, "bg-soft", settings.getValue(Setting.COLOR_BG_SOFT));
        variable(css, "card", settings.getValue(Setting.COLOR_CARD));
        variable(css, "card-hover", settings.getValue(Setting.COLOR_CARD_HOVER));
        variable(css, "border", settings.getValue(Setting.COLOR_BORDER));
        variable(css, "fg", settings.getValue(Setting.COLOR_FG));
        variable(css, "muted", settings.getValue(Setting.COLOR_MUTED));
        variable(css, "accent", settings.getValue(Setting.COLOR_ACCENT));
        variable(css, "accent-2", settings.getValue(Setting.COLOR_ACCENT2));
        variable(css, "accent-3", settings.getValue(Setting.COLOR_ACCENT3));
        variable(css, "on-accent", settings.getValue(Setting.COLOR_ON_ACCENT));
        variable(css, "link", settings.getValue(Setting.COLOR_LINK));
        variable(css, "danger", settings.getValue(Setting.COLOR_DANGER));
        variable(css, "warning", settings.getValue(Setting.COLOR_WARNING));
        variable(css, "success", settings.getValue(Setting.COLOR_SUCCESS));
        variable(css, "info", settings.getValue(Setting.COLOR_INFO));
        css.append("  --gradient: linear-gradient(135deg, var(--accent) 0%, var(--accent-2) 55%, var(--accent-3) 100%);\n");
        css.append("  --radius: ").append(settings.getThemeRadius()).append("px;\n");
        css.append("  --font: ").append(FONTS.getOrDefault(settings.getThemeFont(), FONTS.get("system"))).append(";\n");
        css.append("  --font-mono: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;\n");
        css.append("}\n");
        return css.toString();
    }

    private static void variable(StringBuilder css, String name, String value) {
        css.append("  --").append(name).append(": ").append(value).append(";\n");
    }
}
