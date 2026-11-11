package fr.exemple.todoplan.servlet;

import fr.exemple.todoplan.dao.ProjectDao;
import fr.exemple.todoplan.dao.StepDao;
import fr.exemple.todoplan.dao.TaskDao;
import fr.exemple.todoplan.exception.DataAccessException;
import fr.exemple.todoplan.exception.ValidationException;
import fr.exemple.todoplan.model.SessionUser;
import fr.exemple.todoplan.model.Task;
import fr.exemple.todoplan.model.TaskForm;
import fr.exemple.todoplan.model.TaskPriority;
import fr.exemple.todoplan.model.TaskStatus;
import fr.exemple.todoplan.service.Settings;
import fr.exemple.todoplan.util.Dates;
import fr.exemple.todoplan.util.Logs;
import fr.exemple.todoplan.util.Validation;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * Fiche d'une tâche : consultation, création, modification, suppression, changement de statut
 * et gestion des étapes.
 *
 * <ul>
 *   <li>GET  {@code /task?id=12} : fiche (formulaire prérempli + étapes) ;</li>
 *   <li>GET  {@code /task} (+ {@code ?project=3}) : formulaire de nouvelle tâche ;</li>
 *   <li>POST {@code action=save|delete|set-status|step-add|step-toggle|step-delete}.</li>
 * </ul>
 *
 * <p>Contrôle d'accès : une tâche inexistante OU appartenant à un autre utilisateur donne la même
 * réponse (404). Le projet choisi dans le formulaire est lui aussi vérifié (il doit être à l'utilisateur).
 * Après chaque POST réussi, redirection vers une URL fixe (motif Post/Redirect/Get).</p>
 */
@WebServlet(name = "TaskServlet", urlPatterns = "/task")
public class TaskServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = Logger.getLogger(TaskServlet.class.getName());

    private final transient TaskDao taskDao = new TaskDao();
    private final transient StepDao stepDao = new StepDao();
    private final transient ProjectDao projectDao = new ProjectDao();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        SessionUser user = Servlets.user(request);
        try {
            String idRaw = request.getParameter("id");
            if (idRaw == null || idRaw.isBlank()) {
                // Nouvelle tâche, éventuellement rattachée d'avance à un projet de l'utilisateur
                Long projectId = Servlets.optionalId(request, "project");
                boolean owned = projectId != null && projectDao.findById(projectId, user.getId()).isPresent();
                render(request, response, null, TaskForm.blank(owned ? projectId.toString() : null),
                        HttpServletResponse.SC_OK);
                return;
            }
            Optional<Task> task = taskDao.findById(Validation.id(idRaw), user.getId());
            if (task.isEmpty()) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            render(request, response, task.get(), TaskForm.from(task.get()), HttpServletResponse.SC_OK);
        } catch (ValidationException e) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
        } catch (DataAccessException e) {
            throw new ServletException("Erreur technique pendant la lecture d'une tâche", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        SessionUser user = Servlets.user(request);
        String action = request.getParameter("action");
        try {
            if ("save".equals(action)) {
                save(request, response, user);
                return;
            }
            // Toutes les autres actions portent sur une tâche existante de l'utilisateur
            long taskId = Servlets.requiredId(request, "id");
            Optional<Task> task = taskDao.findById(taskId, user.getId());
            if (task.isEmpty()) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            String detailUrl = request.getContextPath() + "/task?id=" + taskId;
            if ("delete".equals(action)) {
                taskDao.delete(taskId, user.getId());
                LOG.info("Tâche supprimée : id=" + taskId + " user=" + Logs.clean(user.getUsername()));
                response.sendRedirect(request.getContextPath() + "/tasks");
            } else if ("set-status".equals(action)) {
                TaskStatus status = Validation.enumValue(TaskStatus.class, request.getParameter("status"), "Statut");
                taskDao.updateStatus(taskId, user.getId(), status, Dates.today());
                // Retour à la liste si le changement vient d'elle (valeur fixe, jamais une URL du client)
                String back = "list".equals(request.getParameter("back"))
                        ? request.getContextPath() + "/tasks" : detailUrl;
                response.sendRedirect(back);
            } else if ("step-add".equals(action)) {
                addStep(request, response, user, task.get(), detailUrl);
            } else if ("step-toggle".equals(action)) {
                stepDao.toggle(Servlets.requiredId(request, "step"), user.getId());
                response.sendRedirect(detailUrl);
            } else if ("step-delete".equals(action)) {
                stepDao.delete(Servlets.requiredId(request, "step"), user.getId());
                response.sendRedirect(detailUrl);
            } else {
                throw new ValidationException("Action inconnue.");
            }
        } catch (ValidationException e) {
            // Paramètre structurel invalide (identifiant, action...) : requête mal formée
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
        } catch (DataAccessException e) {
            throw new ServletException("Erreur technique pendant la modification d'une tâche", e);
        }
    }

    /** Création ou modification (selon la présence du champ {@code id}). */
    private void save(HttpServletRequest request, HttpServletResponse response, SessionUser user)
            throws ServletException, IOException, ValidationException, DataAccessException {
        String idRaw = request.getParameter("id");
        boolean isNew = idRaw == null || idRaw.isBlank();
        Long id = isNew ? null : Validation.id(idRaw);
        Optional<Task> existing = isNew ? Optional.empty() : taskDao.findById(id, user.getId());
        if (!isNew && existing.isEmpty()) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        try {
            String title = Validation.title(request.getParameter("title"));
            String description = Validation.description(request.getParameter("description"));
            TaskStatus status = Validation.enumValue(TaskStatus.class, request.getParameter("status"), "Statut");
            TaskPriority priority = Validation.enumValue(TaskPriority.class, request.getParameter("priority"), "Priorité");
            LocalDate start = Validation.optionalDate(request.getParameter("startDate"), "Début");
            LocalDate due = Validation.optionalDate(request.getParameter("dueDate"), "Fin prévue");
            Validation.dateOrder(start, due);
            Integer hours = Validation.optionalHours(request.getParameter("estimatedHours"));
            Long projectId = resolveProject(request, user);

            long savedId;
            if (isNew) {
                // Plafond par utilisateur (réglable) : évite de remplir la base
                int maxTasks = Settings.current().getLimitTasks();
                if (taskDao.countByOwner(user.getId()) >= maxTasks) {
                    throw new ValidationException("Limite de " + maxTasks + " tâches atteinte.");
                }
                savedId = taskDao.create(user.getId(), projectId, title, description, status, priority,
                        start, due, hours, Dates.today());
            } else {
                savedId = id;
                taskDao.update(id, user.getId(), projectId, title, description, status, priority,
                        start, due, hours, Dates.today());
            }
            response.sendRedirect(request.getContextPath() + "/task?id=" + savedId);
        } catch (ValidationException e) {
            // Erreur de saisie : on réaffiche le formulaire avec la saisie de l'utilisateur
            request.setAttribute("error", e.getMessage());
            render(request, response, existing.orElse(null), TaskForm.from(request),
                    HttpServletResponse.SC_BAD_REQUEST);
        }
    }

    /** Vérifie que le projet choisi appartient à l'utilisateur ; champ vide = tâche sans projet. */
    private Long resolveProject(HttpServletRequest request, SessionUser user)
            throws ValidationException, DataAccessException {
        String raw = request.getParameter("project");
        if (raw == null || raw.isBlank()) {
            return null;
        }
        long projectId = Validation.id(raw);
        if (projectDao.findById(projectId, user.getId()).isEmpty()) {
            throw new ValidationException("Projet introuvable.");
        }
        return projectId;
    }

    private void addStep(HttpServletRequest request, HttpServletResponse response, SessionUser user,
                         Task task, String detailUrl) throws ServletException, IOException, DataAccessException {
        try {
            String title = Validation.title(request.getParameter("stepTitle"));
            LocalDate due = Validation.optionalDate(request.getParameter("stepDue"), "Échéance de l'étape");
            int maxSteps = Settings.current().getLimitSteps();
            if (stepDao.countByTask(task.getId(), user.getId()) >= maxSteps) {
                throw new ValidationException("Limite de " + maxSteps + " étapes par tâche atteinte.");
            }
            stepDao.add(task.getId(), user.getId(), title, due);
            response.sendRedirect(detailUrl);
        } catch (ValidationException e) {
            request.setAttribute("stepError", e.getMessage());
            render(request, response, task, TaskForm.from(task), HttpServletResponse.SC_BAD_REQUEST);
        }
    }

    private void render(HttpServletRequest request, HttpServletResponse response, Task task, TaskForm form,
                        int status) throws ServletException, IOException {
        SessionUser user = Servlets.user(request);
        try {
            request.setAttribute("projects", projectDao.findByOwner(user.getId()));
            if (task != null) {
                request.setAttribute("steps", stepDao.findByTask(task.getId(), user.getId()));
            }
        } catch (DataAccessException e) {
            throw new ServletException("Erreur technique pendant l'affichage d'une tâche", e);
        }
        request.setAttribute("task", task);
        request.setAttribute("form", form);
        request.setAttribute("statuses", TaskStatus.values());
        request.setAttribute("priorities", TaskPriority.values());
        response.setStatus(status);
        Servlets.forward(request, response, "task");
    }
}
