package fr.exemple.todoplan.service;

import fr.exemple.todoplan.model.AgendaEvent;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Construit la grille de l'agenda (vue mensuelle ou hebdomadaire) à partir d'une liste d'événements.
 *
 * <p>Classe sans accès à la base ni au serveur web : elle se teste en isolation. La grille commence
 * toujours un lundi et finit un dimanche.</p>
 */
public final class AgendaBuilder {

    /** Type de vue. */
    public enum ViewType {
        MONTH("month", "Mois"),
        WEEK("week", "Semaine");

        private final String param;
        private final String label;

        ViewType(String param, String label) {
            this.param = param;
            this.label = label;
        }

        /** Valeur du paramètre d'URL {@code view}. */
        public String getParam() {
            return param;
        }

        public String getLabel() {
            return label;
        }

        /** Retrouve la vue depuis le paramètre d'URL ; mois par défaut si la valeur est inconnue. */
        public static ViewType fromParam(String value) {
            return WEEK.param.equals(value) ? WEEK : MONTH;
        }
    }

    /** Période (inclusive) à charger en base pour remplir la grille. */
    public record Range(LocalDate from, LocalDate to) {
    }

    /** Un jour de la grille. */
    public static final class Day {
        private final LocalDate date;
        private final boolean inPeriod;
        private final boolean today;
        private final List<AgendaEvent> events;

        Day(LocalDate date, boolean inPeriod, boolean today, List<AgendaEvent> events) {
            this.date = date;
            this.inPeriod = inPeriod;
            this.today = today;
            this.events = events;
        }

        public LocalDate getDate() {
            return date;
        }

        public int getDayOfMonth() {
            return date.getDayOfMonth();
        }

        /** Faux pour les jours de la grille qui appartiennent au mois précédent ou suivant. */
        public boolean isInPeriod() {
            return inPeriod;
        }

        public boolean isToday() {
            return today;
        }

        public boolean isWeekend() {
            DayOfWeek day = date.getDayOfWeek();
            return day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY;
        }

        public List<AgendaEvent> getEvents() {
            return events;
        }

        /** Libellé court, ex. « lun. 03 » (utilisé en affichage mobile). */
        public String getLabel() {
            return date.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.FRENCH)
                    + " " + String.format("%02d", date.getDayOfMonth());
        }
    }

    /** Vue prête à afficher. */
    public static final class View {
        private final ViewType type;
        private final String title;
        private final LocalDate anchor;
        private final LocalDate previous;
        private final LocalDate next;
        private final List<List<Day>> weeks;

        View(ViewType type, String title, LocalDate anchor, LocalDate previous, LocalDate next,
             List<List<Day>> weeks) {
            this.type = type;
            this.title = title;
            this.anchor = anchor;
            this.previous = previous;
            this.next = next;
            this.weeks = weeks;
        }

        public ViewType getType() {
            return type;
        }

        public String getTitle() {
            return title;
        }

        /** Date de référence de la vue (1er du mois, ou lundi de la semaine). */
        public LocalDate getAnchor() {
            return anchor;
        }

        public LocalDate getPrevious() {
            return previous;
        }

        public LocalDate getNext() {
            return next;
        }

        public List<List<Day>> getWeeks() {
            return weeks;
        }
    }

    private AgendaBuilder() {
    }

    /** Période à demander à la base pour {@code anchor} dans la vue {@code type}. */
    public static Range range(ViewType type, LocalDate anchor) {
        if (type == ViewType.WEEK) {
            LocalDate monday = anchor.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            return new Range(monday, monday.plusDays(6));
        }
        LocalDate first = anchor.withDayOfMonth(1);
        LocalDate last = first.plusMonths(1).minusDays(1);
        return new Range(first.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)),
                last.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY)));
    }

    /** Assemble la grille : répartit les événements par jour et prépare la navigation. */
    public static View build(ViewType type, LocalDate anchorDate, LocalDate today, List<AgendaEvent> events) {
        Range range = range(type, anchorDate);
        LocalDate anchor = type == ViewType.WEEK ? range.from() : anchorDate.withDayOfMonth(1);

        Map<LocalDate, List<AgendaEvent>> byDay = new TreeMap<>();
        for (AgendaEvent event : events) {
            byDay.computeIfAbsent(event.getDate(), d -> new ArrayList<>()).add(event);
        }
        // Dans un jour : débuts, puis étapes, puis fins prévues ; ensuite ordre alphabétique
        Comparator<AgendaEvent> order = Comparator
                .comparingInt((AgendaEvent e) -> rank(e.getType()))
                .thenComparing(e -> e.getTitle().toLowerCase(Locale.ROOT));
        byDay.values().forEach(list -> list.sort(order));

        List<List<Day>> weeks = new ArrayList<>();
        List<Day> week = new ArrayList<>();
        for (LocalDate date = range.from(); !date.isAfter(range.to()); date = date.plusDays(1)) {
            boolean inPeriod = type == ViewType.WEEK
                    || (date.getYear() == anchor.getYear() && date.getMonth() == anchor.getMonth());
            week.add(new Day(date, inPeriod, date.equals(today), byDay.getOrDefault(date, List.of())));
            if (week.size() == 7) {
                weeks.add(week);
                week = new ArrayList<>();
            }
        }

        String title;
        LocalDate previous;
        LocalDate next;
        if (type == ViewType.WEEK) {
            title = "Semaine du " + format(range.from()) + " au " + format(range.to());
            previous = anchor.minusWeeks(1);
            next = anchor.plusWeeks(1);
        } else {
            String month = anchor.getMonth().getDisplayName(TextStyle.FULL, Locale.FRENCH);
            title = Character.toUpperCase(month.charAt(0)) + month.substring(1) + " " + anchor.getYear();
            previous = anchor.minusMonths(1);
            next = anchor.plusMonths(1);
        }
        return new View(type, title, anchor, previous, next, weeks);
    }

    private static int rank(AgendaEvent.Type type) {
        return switch (type) {
            case TASK_START -> 0;
            case STEP_DUE -> 1;
            case TASK_DUE -> 2;
        };
    }

    private static String format(LocalDate date) {
        return String.format("%02d/%02d/%d", date.getDayOfMonth(), date.getMonthValue(), date.getYear());
    }
}
