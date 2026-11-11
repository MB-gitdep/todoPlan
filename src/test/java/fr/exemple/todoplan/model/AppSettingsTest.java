package fr.exemple.todoplan.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.ZoneId;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AppSettingsTest {

    @Test
    void defaultsMatchTheFactorySettings() {
        AppSettings app = AppSettings.defaults();
        assertEquals("todoPlan", app.getName());
        assertTrue(app.isHelpIcons());
        assertEquals("dark", app.getColorScheme());
        assertEquals("month", app.getAgendaView());
        assertEquals(14, app.getDueSoonDays());
        assertEquals(100, app.getLimitProjects());
        assertEquals(2000, app.getLimitTasks());
        assertEquals(50, app.getLimitSteps());
        assertEquals(5, app.getMaxAttempts());
        assertEquals(15, app.getLockMinutes());
        assertEquals(30, app.getSessionMinutes());
        assertEquals(ZoneId.of("Europe/Paris"), app.getZone());
        assertFalse(app.isLogoPresent());
        assertFalse(app.isFaviconPresent());
    }

    @Test
    void storedValuesOverrideDefaults() {
        AppSettings app = AppSettings.of(Map.of("app.name", "Mon planning", "limit.tasks", "10", "ui.helpIcons", "false"), 0, 0);
        assertEquals("Mon planning", app.getName());
        assertEquals(10, app.getLimitTasks());
        assertFalse(app.isHelpIcons());
    }

    @Test
    void invalidStoredValuesFallBackToDefaults() {
        AppSettings app = AppSettings.of(Map.of(
                "color.bg", "pas-une-couleur", "limit.tasks", "-3", "app.timezone", "Mars/Olympus", "app.name", ""), 0, 0);
        assertEquals("#0a1128", app.getValue(Setting.COLOR_BG));
        assertEquals(2000, app.getLimitTasks());
        assertEquals(ZoneId.of("Europe/Paris"), app.getZone());
        assertEquals("todoPlan", app.getName());
    }

    @Test
    void unknownStoredKeysAreIgnored() {
        AppSettings app = AppSettings.of(Map.of("cle.inconnue", "x"), 0, 0);
        assertEquals(Setting.values().length, app.asFormValues().size());
    }

    @Test
    void versionChangesWhenSomethingChangesAndIsStableOtherwise() {
        String base = AppSettings.defaults().getVersion();
        assertEquals(base, AppSettings.defaults().getVersion());
        assertNotEquals(base, AppSettings.of(Map.of("color.accent", "#ff0000"), 0, 0).getVersion());
        assertNotEquals(base, AppSettings.of(Map.of(), 123, 0).getVersion());
        assertNotEquals(base, AppSettings.of(Map.of(), 0, 456).getVersion());
    }

    @Test
    void imagesArePresentOnlyWhenAVersionIsGiven() {
        AppSettings app = AppSettings.of(Map.of(), 1700000000000L, 0);
        assertTrue(app.isLogoPresent());
        assertFalse(app.isFaviconPresent());
        assertEquals(1700000000000L, app.getLogoVersion());
    }
}
