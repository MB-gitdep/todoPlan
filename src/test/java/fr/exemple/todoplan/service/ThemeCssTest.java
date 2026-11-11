package fr.exemple.todoplan.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.exemple.todoplan.model.AppSettings;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ThemeCssTest {

    @Test
    void defaultThemeContainsTheFactoryVariables() {
        String css = ThemeCss.build(AppSettings.defaults());
        assertTrue(css.contains("color-scheme: dark;"));
        assertTrue(css.contains("--bg: #0a1128;"));
        assertTrue(css.contains("--accent: #22d3ee;"));
        assertTrue(css.contains("--on-accent: #04122b;"));
        assertTrue(css.contains("--radius: 10px;"));
        assertTrue(css.contains("--gradient: linear-gradient("));
        assertTrue(css.contains("--font: system-ui"));
    }

    @Test
    void customSettingsAreApplied() {
        AppSettings app = AppSettings.of(Map.of("theme.mode", "light", "theme.font", "mono",
                "theme.radius", "20", "color.accent", "#FF0000"), 0, 0);
        String css = ThemeCss.build(app);
        assertTrue(css.contains("color-scheme: light;"));
        assertTrue(css.contains("--font: ui-monospace"));
        assertTrue(css.contains("--radius: 20px;"));
        assertTrue(css.contains("--accent: #ff0000;"));
    }

    @Test
    void hostileValuesCanNeverReachTheStylesheet() {
        AppSettings app = AppSettings.of(Map.of(
                "color.bg", "#000;}body{display:none}",
                "color.fg", "url(http://evil.example/x)",
                "theme.font", "Arial;}@import url(//evil.example/x.css);",
                "theme.radius", "10px;}"), 0, 0);
        String css = ThemeCss.build(app);
        assertFalse(css.contains("evil"));
        assertFalse(css.contains("@import"));
        assertFalse(css.contains("display:none"));
        assertFalse(css.contains("url("));
        assertTrue(css.contains("--bg: #0a1128;"));   // retour à la valeur par défaut
        assertTrue(css.contains("--radius: 10px;"));
    }
}
