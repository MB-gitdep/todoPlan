package fr.exemple.todoplan.model;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Préréglages de couleurs applicables en un clic depuis la page de paramétrage.
 * Chaque tableau suit l'ordre de {@link Setting#colorSettings()} :
 * fond, champs, cartes, cartes survolées, bordures, texte, texte secondaire, accents 1-2-3,
 * texte sur boutons, liens, danger, avertissement, succès, information.
 */
public enum ThemePreset {
    NIGHT("Bleu nuit (défaut)", "dark", new String[] {
        "#0a1128", "#0e1836", "#121d40", "#18264f", "#25365f", "#e8ecf8", "#94a0c4",
        "#22d3ee", "#6366f1", "#ec4899", "#04122b", "#7dd3fc", "#f87171", "#fbbf24", "#34d399", "#60a5fa"}),
    GRAPHITE("Graphite", "dark", new String[] {
        "#111214", "#17191c", "#1c1f23", "#25292e", "#33383f", "#eceff3", "#9aa3ad",
        "#38bdf8", "#818cf8", "#f472b6", "#0b1020", "#7cc7f5", "#f87171", "#fbbf24", "#4ade80", "#60a5fa"}),
    LIGHT("Clair", "light", new String[] {
        "#f3f5fb", "#eef1f8", "#ffffff", "#f0f3fa", "#d5dbea", "#1b2438", "#5b6786",
        "#0891b2", "#4f46e5", "#db2777", "#ffffff", "#0b6fb8", "#dc2626", "#b45309", "#15803d", "#2563eb"}),
    FOREST("Forêt", "dark", new String[] {
        "#07140f", "#0b1c15", "#0f261c", "#143226", "#1f4a37", "#e6f4ec", "#8fb3a0",
        "#34d399", "#22c55e", "#a3e635", "#04140c", "#6ee7b7", "#f87171", "#fbbf24", "#4ade80", "#5eead4"});

    private final String label;
    private final String mode;
    private final String[] colors;

    ThemePreset(String label, String mode, String[] colors) {
        this.label = label;
        this.mode = mode;
        this.colors = colors;
    }

    public String getLabel() {
        return label;
    }

    /** Valeurs à enregistrer : les 16 couleurs et le mode (sombre / clair). */
    public Map<Setting, String> settingValues() {
        List<Setting> settings = Setting.colorSettings();
        Map<Setting, String> values = new EnumMap<>(Setting.class);
        for (int i = 0; i < settings.size(); i++) {
            values.put(settings.get(i), colors[i]);
        }
        values.put(Setting.THEME_MODE, mode);
        return values;
    }

    /** Couleur principale d'aperçu (accent 1) pour représenter le préréglage. */
    public String getPreviewAccent() {
        return colors[7];
    }

    public String getPreviewBackground() {
        return colors[0];
    }
}
