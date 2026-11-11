package fr.exemple.todoplan.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.exemple.todoplan.service.ChangelogParser.Release;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class ChangelogParserTest {

    private static final String SAMPLE = String.join("\n",
            "# Journal", "", "Introduction ignorée.", "",
            "## [Non publié]", "",
            "## [2.0.0] - 2026-11-03", "",
            "> Version majeure : renommage.", "",
            "### Ajouté", "- **Projets** : nom et `couleur`.",
            "- Agenda mensuel,", "  avec export.", "",
            "### Corrigé", "- Un bug.", "",
            "## [1.0.0] - 2026-10-28", "### Ajouté", "- Première version.");

    @Test
    void parsesReleasesSectionsAndItems() {
        List<Release> releases = ChangelogParser.parse(SAMPLE);
        assertEquals(2, releases.size());                          // « Non publié » vide est ignoré
        Release latest = releases.get(0);
        assertEquals("2.0.0", latest.getVersion());
        assertEquals("2026-11-03", latest.getDate());
        assertEquals(List.of("Version majeure : renommage."), latest.getNotes());
        assertEquals(2, latest.getSections().size());
        assertEquals("Ajouté", latest.getSections().get(0).getTitle());
        assertEquals(2, latest.getSections().get(0).getItems().size());
    }

    @Test
    void removesLightMarkdownAndJoinsContinuationLines() {
        Release latest = ChangelogParser.parse(SAMPLE).get(0);
        assertEquals("Projets : nom et couleur.", latest.getSections().get(0).getItems().get(0));
        assertEquals("Agenda mensuel, avec export.", latest.getSections().get(0).getItems().get(1));
    }

    @Test
    void emptyOrIrrelevantContentGivesNoReleases() {
        assertTrue(ChangelogParser.parse("").isEmpty());
        assertTrue(ChangelogParser.parse("Juste du texte\n- une puce orpheline").isEmpty());
    }

    @Test
    void htmlInTheFileIsKeptAsPlainTextForTheViewToEscape() {
        Release release = ChangelogParser.parse("## [1.0.0] - 2026-01-01\n### Ajouté\n- <script>alert(1)</script>").get(0);
        assertEquals("<script>alert(1)</script>", release.getSections().get(0).getItems().get(0));
    }

    /** Garde-fou : le journal doit être mis à jour à chaque version (même numéro que le pom.xml). */
    @Test
    void theRealChangelogStartsWithTheCurrentProjectVersion() throws Exception {
        String pom = Files.readString(Path.of("pom.xml"));
        Matcher version = Pattern.compile("<artifactId>todoplan</artifactId>(?:\\s|<!--.*?-->)*<version>([^<]+)</version>", Pattern.DOTALL).matcher(pom);
        assertTrue(version.find(), "version introuvable dans pom.xml");
        List<Release> releases = ChangelogParser.parse(Files.readString(Path.of("CHANGELOG.md")));
        assertFalse(releases.isEmpty());
        assertEquals(version.group(1), releases.get(0).getVersion(),
                "CHANGELOG.md n'a pas d'entrée pour la version " + version.group(1));
    }
}
