package fr.exemple.todoplan.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.exemple.todoplan.exception.ValidationException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SettingTest {

    @Test
    void everyDefaultValueIsValid() throws Exception {
        for (Setting setting : Setting.values()) {
            assertEquals(setting.getDefaultValue(), setting.validate(setting.getDefaultValue()),
                    "valeur par défaut invalide : " + setting.getKey());
        }
    }

    @Test
    void keysAreUniqueAndEveryoneHasLabelAndHelp() {
        Set<String> keys = new HashSet<>();
        for (Setting setting : Setting.values()) {
            assertTrue(keys.add(setting.getKey()), "clé en double : " + setting.getKey());
            assertFalse(setting.getLabel().isBlank());
            assertFalse(setting.getHelp().isBlank(), "aide manquante : " + setting.getKey());
            assertEquals("s." + setting.getKey(), setting.getInputName());
            assertEquals(setting, Setting.byKey(setting.getKey()));
        }
        assertNull(Setting.byKey("n.existe.pas"));
    }

    @Test
    void groupedContainsEverySettingExactlyOnce() {
        int total = Setting.grouped().values().stream().mapToInt(List::size).sum();
        assertEquals(Setting.values().length, total);
        assertEquals(16, Setting.colorSettings().size());
    }

    @Test
    void colorsMustBeSixDigitHexAndAreLowercased() throws Exception {
        assertEquals("#abcdef", Setting.COLOR_BG.validate(" #ABCDEF "));
        for (String bad : new String[] {"red", "#fff", "#12345g", "123456", "url(x)", "#123456;}body{display:none",
                "#12345678", "", null}) {
            assertThrows(ValidationException.class, () -> Setting.COLOR_BG.validate(bad), "accepté à tort : " + bad);
        }
    }

    @Test
    void integersAreCheckedAgainstTheirBounds() throws Exception {
        assertEquals("5", Setting.MAX_ATTEMPTS.validate(" 5 "));
        assertEquals("3", Setting.MAX_ATTEMPTS.validate("3"));
        assertEquals("20", Setting.MAX_ATTEMPTS.validate("20"));
        for (String bad : new String[] {"2", "21", "abc", "", "1.5", "-4"}) {
            assertThrows(ValidationException.class, () -> Setting.MAX_ATTEMPTS.validate(bad), "accepté à tort : " + bad);
        }
    }

    @Test
    void choicesMustBeOneOfTheOfferedValues() throws Exception {
        assertEquals("week", Setting.AGENDA_VIEW.validate("week"));
        assertThrows(ValidationException.class, () -> Setting.AGENDA_VIEW.validate("year"));
        assertThrows(ValidationException.class, () -> Setting.THEME_FONT.validate("Comic Sans; background:url(x)"));
    }

    @Test
    void textRulesDependOnMinimumAndMaximumLength() throws Exception {
        assertEquals("Mon outil", Setting.APP_NAME.validate("  Mon outil "));
        assertThrows(ValidationException.class, () -> Setting.APP_NAME.validate("   "));            // nom obligatoire
        assertThrows(ValidationException.class, () -> Setting.APP_NAME.validate("x".repeat(41)));
        assertThrows(ValidationException.class, () -> Setting.APP_NAME.validate("a\nb"));
        assertEquals("", Setting.LOGIN_MESSAGE.validate(""));                                       // facultatif
        assertThrows(ValidationException.class, () -> Setting.FOOTER_TEXT.validate("x".repeat(201)));
    }

    @Test
    void booleansAreNormalised() throws Exception {
        assertEquals("true", Setting.HELP_ICONS.validate("true"));
        assertEquals("false", Setting.HELP_ICONS.validate("nimportequoi"));
        assertEquals("false", Setting.HELP_ICONS.validate(null));
    }

    @Test
    void timezonesMustBeKnown() throws Exception {
        assertEquals("America/Montreal", Setting.TIMEZONE.validate("America/Montreal"));
        assertThrows(ValidationException.class, () -> Setting.TIMEZONE.validate("Mars/Olympus"));
        assertThrows(ValidationException.class, () -> Setting.TIMEZONE.validate(""));
    }

    @Test
    void choiceSettingsOfferOptionsAndOthersDoNot() {
        assertNotNull(Setting.THEME_MODE.getOptions());
        assertEquals(2, Setting.THEME_MODE.getOptions().size());
        assertTrue(Setting.APP_NAME.getOptions().isEmpty());
    }
}
