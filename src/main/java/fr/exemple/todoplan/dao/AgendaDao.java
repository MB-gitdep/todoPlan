package fr.exemple.todoplan.dao;

import fr.exemple.todoplan.db.Database;
import fr.exemple.todoplan.exception.DataAccessException;
import fr.exemple.todoplan.model.AgendaEvent;
import fr.exemple.todoplan.model.ProjectColor;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Événements de l'agenda : débuts et fins prévues de tâches, échéances d'étapes, sur une période.
 * Trois requêtes simples et paramétrées, toutes filtrées par propriétaire.
 */
public class AgendaDao {

    private static final String TASK_FROM =
            "FROM task t LEFT JOIN project p ON p.id = t.project_id WHERE t.owner_id = ? ";
    private static final String STEP_FROM =
            "FROM task_step s JOIN task t ON t.id = s.task_id LEFT JOIN project p ON p.id = t.project_id "
            + "WHERE t.owner_id = ? ";

    /**
     * Événements dont la date est comprise entre {@code from} et {@code to} (inclus).
     *
     * @param projectId si non {@code null}, limite l'agenda aux tâches de ce projet
     */
    public List<AgendaEvent> findEvents(long ownerId, LocalDate from, LocalDate to, Long projectId)
            throws DataAccessException {
        String projectFilter = projectId == null ? "" : "AND t.project_id = ? ";
        List<AgendaEvent> events = new ArrayList<>();
        try (Connection connection = Database.getConnection()) {
            for (String column : new String[] {"start_date", "due_date"}) {
                AgendaEvent.Type type = "start_date".equals(column)
                        ? AgendaEvent.Type.TASK_START : AgendaEvent.Type.TASK_DUE;
                // "column" vient de la liste fixe ci-dessus, jamais du client
                String sql = "SELECT t.id, t.title, t." + column + " AS d, (t.status = 'DONE') AS done, "
                        + "p.color AS color " + TASK_FROM + "AND t." + column + " BETWEEN ? AND ? "
                        + projectFilter + "ORDER BY d, t.id";
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    bind(statement, ownerId, from, to, projectId);
                    try (ResultSet rs = statement.executeQuery()) {
                        while (rs.next()) {
                            events.add(new AgendaEvent(rs.getObject("d", LocalDate.class), type, rs.getLong("id"),
                                    rs.getString("title"), rs.getString("title"), color(rs),
                                    rs.getBoolean("done")));
                        }
                    }
                }
            }
            String stepSql = "SELECT t.id, t.title AS task_title, s.title, s.due_date AS d, s.done, "
                    + "p.color AS color " + STEP_FROM + "AND s.due_date BETWEEN ? AND ? "
                    + projectFilter + "ORDER BY d, s.id";
            try (PreparedStatement statement = connection.prepareStatement(stepSql)) {
                bind(statement, ownerId, from, to, projectId);
                try (ResultSet rs = statement.executeQuery()) {
                    while (rs.next()) {
                        events.add(new AgendaEvent(rs.getObject("d", LocalDate.class), AgendaEvent.Type.STEP_DUE,
                                rs.getLong("id"), rs.getString("title"), rs.getString("task_title"),
                                color(rs), rs.getBoolean("done")));
                    }
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Lecture de l'agenda impossible", e);
        }
        return events;
    }

    private static void bind(PreparedStatement statement, long ownerId, LocalDate from, LocalDate to,
                             Long projectId) throws SQLException {
        statement.setLong(1, ownerId);
        statement.setObject(2, from);
        statement.setObject(3, to);
        if (projectId != null) {
            statement.setLong(4, projectId);
        }
    }

    private static ProjectColor color(ResultSet rs) throws SQLException {
        String value = rs.getString("color");
        return value == null ? null : ProjectColor.valueOf(value);
    }
}
