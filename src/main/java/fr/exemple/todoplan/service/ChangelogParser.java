package fr.exemple.todoplan.service;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lit le fichier CHANGELOG.md (format « Keep a Changelog ») pour l'afficher dans l'application.
 *
 * <p>Seul le format utilisé par le projet est géré : titres {@code ## [version] - date},
 * sous-titres {@code ### Rubrique}, puces {@code - texte} (avec lignes de suite indentées) et notes
 * {@code > texte}. Le texte est rendu tel quel par les pages (échappé), sans HTML issu du fichier.</p>
 */
public final class ChangelogParser {

    private static final Pattern RELEASE = Pattern.compile("^##\\s+\\[(.+?)](?:\\s+-\\s+(.+))?\\s*$");
    private static final Pattern SECTION = Pattern.compile("^###\\s+(.+?)\\s*$");
    private static final Pattern ITEM = Pattern.compile("^-\\s+(.+)$");
    private static final Pattern CONTINUATION = Pattern.compile("^\\s{2,}(\\S.*)$");
    private static final Pattern NOTE = Pattern.compile("^>\\s?(.*)$");

    private ChangelogParser() {
    }

    /** Une rubrique d'une version (Ajouté, Modifié, Corrigé, Sécurité...). */
    public static final class Section {
        private final String title;
        private final List<String> items = new ArrayList<>();

        Section(String title) {
            this.title = title;
        }

        public String getTitle() {
            return title;
        }

        public List<String> getItems() {
            return items;
        }
    }

    /** Une version publiée. */
    public static final class Release {
        private final String version;
        private final String date;
        private final List<String> notes = new ArrayList<>();
        private final List<Section> sections = new ArrayList<>();

        Release(String version, String date) {
            this.version = version;
            this.date = date == null ? "" : date;
        }

        public String getVersion() {
            return version;
        }

        public String getDate() {
            return date;
        }

        public List<String> getNotes() {
            return notes;
        }

        public List<Section> getSections() {
            return sections;
        }
    }

    /** Analyse le contenu du fichier ; les versions sans contenu (ex. « Non publié » vide) sont ignorées. */
    public static List<Release> parse(String markdown) {
        List<Release> releases = new ArrayList<>();
        Release release = null;
        Section section = null;
        String lastItem = null;

        for (String line : markdown.split("\\R")) {
            Matcher m = RELEASE.matcher(line);
            if (m.matches()) {
                release = new Release(m.group(1), m.group(2));
                releases.add(release);
                section = null;
                lastItem = null;
                continue;
            }
            if (release == null) {
                continue; // introduction du fichier : ignorée
            }
            m = SECTION.matcher(line);
            if (m.matches()) {
                section = new Section(m.group(1));
                release.sections.add(section);
                lastItem = null;
                continue;
            }
            m = NOTE.matcher(line);
            if (m.matches() && section == null) {
                if (!m.group(1).isBlank()) {
                    release.notes.add(clean(m.group(1)));
                }
                continue;
            }
            m = ITEM.matcher(line);
            if (m.matches() && section != null) {
                section.items.add(clean(m.group(1)));
                lastItem = m.group(1);
                continue;
            }
            m = CONTINUATION.matcher(line);
            if (m.matches() && section != null && lastItem != null && !section.items.isEmpty()) {
                int last = section.items.size() - 1;
                section.items.set(last, section.items.get(last) + " " + clean(m.group(1)));
            }
        }
        releases.removeIf(r -> r.sections.isEmpty() && r.notes.isEmpty());
        return releases;
    }

    /** Retire la mise en forme Markdown légère (accents graves et gras) : le texte reste lisible tel quel. */
    private static String clean(String text) {
        return text.replace("`", "").replace("**", "");
    }
}
