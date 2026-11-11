package fr.exemple.todoplan.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

class ThemePresetTest {

    @Test
    void everyPresetDefinesEveryColorWithAValidValue() throws Exception {
        for (ThemePreset preset : ThemePreset.values()) {
            Map<Setting, String> values = preset.settingValues();
            assertEquals(Setting.colorSettings().size() + 1, values.size(), preset.name());
            for (Setting color : Setting.colorSettings()) {
                String value = values.get(color);
                assertEquals(value, color.validate(value), preset + " / " + color.getKey());
            }
            assertEquals(values.get(Setting.THEME_MODE), Setting.THEME_MODE.validate(values.get(Setting.THEME_MODE)));
        }
    }

    @Test
    void theDefaultPresetEqualsTheFactoryColors() {
        Map<Setting, String> night = ThemePreset.NIGHT.settingValues();
        for (Setting color : Setting.colorSettings()) {
            assertEquals(color.getDefaultValue(), night.get(color), color.getKey());
        }
        assertEquals(Setting.THEME_MODE.getDefaultValue(), night.get(Setting.THEME_MODE));
    }

    @Test
    void lightPresetSwitchesTheModeToLight() {
        assertEquals("light", ThemePreset.LIGHT.settingValues().get(Setting.THEME_MODE));
        assertTrue(ThemePreset.GRAPHITE.settingValues().get(Setting.THEME_MODE).equals("dark"));
    }
}
