package fr.exemple.todoplan.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.exemple.todoplan.model.AgendaEvent;
import fr.exemple.todoplan.model.AgendaEvent.Type;
import fr.exemple.todoplan.service.AgendaBuilder.Day;
import fr.exemple.todoplan.service.AgendaBuilder.View;
import fr.exemple.todoplan.service.AgendaBuilder.ViewType;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class AgendaBuilderTest {

    private static AgendaEvent event(LocalDate date, Type type, String title) {
        return new AgendaEvent(date, type, 1L, title, "tâche", null, false);
    }

    @Test
    void monthGridStartsOnMondayAndEndsOnSunday() {
        // Novembre 2026 : le 1er est un dimanche, le 30 un lundi
        View view = AgendaBuilder.build(ViewType.MONTH, LocalDate.of(2026, 11, 17), LocalDate.of(2026, 11, 3), List.of());
        List<List<Day>> weeks = view.getWeeks();
        assertEquals(DayOfWeek.MONDAY, weeks.get(0).get(0).getDate().getDayOfWeek());
        assertEquals(LocalDate.of(2026, 10, 26), weeks.get(0).get(0).getDate());
        List<Day> last = weeks.get(weeks.size() - 1);
        assertEquals(DayOfWeek.SUNDAY, last.get(6).getDate().getDayOfWeek());
        assertEquals(LocalDate.of(2026, 12, 6), last.get(6).getDate());
        weeks.forEach(w -> assertEquals(7, w.size()));
        assertEquals(6, weeks.size());
        assertEquals("Novembre 2026", view.getTitle());
    }

    @Test
    void daysOutsideTheMonthAreFlaggedAndTodayIsMarked() {
        View view = AgendaBuilder.build(ViewType.MONTH, LocalDate.of(2026, 11, 17), LocalDate.of(2026, 11, 3), List.of());
        List<Day> days = view.getWeeks().stream().flatMap(List::stream).toList();
        assertFalse(days.get(0).isInPeriod());                       // 26 octobre
        Day nov3 = days.stream().filter(d -> d.getDate().equals(LocalDate.of(2026, 11, 3))).findFirst().orElseThrow();
        assertTrue(nov3.isInPeriod());
        assertTrue(nov3.isToday());
        assertEquals(1, days.stream().filter(Day::isToday).count());
    }

    @Test
    void weekViewHasSevenDaysFromMonday() {
        View view = AgendaBuilder.build(ViewType.WEEK, LocalDate.of(2026, 11, 5), LocalDate.of(2026, 11, 3), List.of());
        assertEquals(1, view.getWeeks().size());
        assertEquals(LocalDate.of(2026, 11, 2), view.getWeeks().get(0).get(0).getDate());
        assertEquals(LocalDate.of(2026, 11, 8), view.getWeeks().get(0).get(6).getDate());
        assertEquals(LocalDate.of(2026, 11, 2), view.getAnchor());
        assertEquals(LocalDate.of(2026, 10, 26), view.getPrevious());
        assertEquals(LocalDate.of(2026, 11, 9), view.getNext());
    }

    @Test
    void monthNavigationMovesByOneMonth() {
        View view = AgendaBuilder.build(ViewType.MONTH, LocalDate.of(2026, 1, 31), LocalDate.of(2026, 1, 31), List.of());
        assertEquals(LocalDate.of(2026, 1, 1), view.getAnchor());
        assertEquals(LocalDate.of(2025, 12, 1), view.getPrevious());
        assertEquals(LocalDate.of(2026, 2, 1), view.getNext());
    }

    @Test
    void eventsAreGroupedByDayAndSorted() {
        LocalDate day = LocalDate.of(2026, 11, 10);
        List<AgendaEvent> events = List.of(
                event(day, Type.TASK_DUE, "B fin"),
                event(day, Type.TASK_START, "Z début"),
                event(day, Type.STEP_DUE, "M étape"),
                event(day, Type.TASK_START, "A début"));
        View view = AgendaBuilder.build(ViewType.MONTH, day, LocalDate.of(2026, 11, 3), events);
        Day cell = view.getWeeks().stream().flatMap(List::stream)
                .filter(d -> d.getDate().equals(day)).findFirst().orElseThrow();
        assertEquals(List.of("A début", "Z début", "M étape", "B fin"),
                cell.getEvents().stream().map(AgendaEvent::getTitle).toList());
    }

    @Test
    void unknownViewParameterFallsBackToMonth() {
        assertEquals(ViewType.MONTH, ViewType.fromParam("nimportequoi"));
        assertEquals(ViewType.MONTH, ViewType.fromParam(null));
        assertEquals(ViewType.WEEK, ViewType.fromParam("week"));
    }

    @Test
    void rangeCoversTheWholeGrid() {
        AgendaBuilder.Range range = AgendaBuilder.range(ViewType.MONTH, LocalDate.of(2026, 11, 17));
        assertEquals(LocalDate.of(2026, 10, 26), range.from());
        assertEquals(LocalDate.of(2026, 12, 6), range.to());
    }
}
