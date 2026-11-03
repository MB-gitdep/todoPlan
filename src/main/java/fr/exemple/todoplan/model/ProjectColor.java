package fr.exemple.todoplan.model;

/**
 * Couleurs disponibles pour repérer un projet (liste fermée).
 *
 * <p>On expose une classe CSS ({@code c-cyan}...) et non un code couleur : la politique de
 * sécurité du site interdit les styles « inline », et les couleurs restent ainsi
 * définies à un seul endroit (theme.css).</p>
 */
public enum ProjectColor {
    CYAN("Cyan", "c-cyan"),
    BLUE("Bleu", "c-blue"),
    VIOLET("Violet", "c-violet"),
    PINK("Rose", "c-pink"),
    GREEN("Vert", "c-green"),
    ORANGE("Orange", "c-orange");

    private final String label;
    private final String cssClass;

    ProjectColor(String label, String cssClass) {
        this.label = label;
        this.cssClass = cssClass;
    }

    public String getLabel() {
        return label;
    }

    public String getCssClass() {
        return cssClass;
    }
}
