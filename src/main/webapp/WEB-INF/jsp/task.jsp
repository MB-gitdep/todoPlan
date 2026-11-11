<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="isEdit" value="${not empty task}"/>
<c:set var="pageTitle" value="${isEdit ? task.title : 'Nouvelle tâche'}"/>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<main class="page">
  <div class="page-head">
    <h1>
      <c:choose>
        <c:when test="${isEdit}"><c:out value="${task.title}"/></c:when>
        <c:otherwise>Nouvelle tâche</c:otherwise>
      </c:choose>
    </h1>
    <a class="button secondary" href="${ctx}/tasks">← Toutes les tâches</a>
  </div>

  <c:if test="${not empty error}">
    <p class="alert" role="alert"><c:out value="${error}"/></p>
  </c:if>

  <%-- Récapitulatif et changement de statut rapide (tâche existante uniquement) --%>
  <c:if test="${isEdit}">
    <section class="card">
      <dl class="facts">
        <div>
          <dt>Projet</dt>
          <dd>
            <c:choose>
              <c:when test="${not empty task.projectId}">
                <a class="chip ${task.projectColor.cssClass}" href="${ctx}/project?id=${task.projectId}"><c:out value="${task.projectName}"/></a>
              </c:when>
              <c:otherwise>—</c:otherwise>
            </c:choose>
          </dd>
        </div>
        <div><dt>Priorité</dt><dd><span class="badge ${task.priority.cssClass}"><c:out value="${task.priority.label}"/></span></dd></div>
        <div><dt>Début</dt><dd><c:out value="${empty task.startDateFormatted ? '—' : task.startDateFormatted}"/></dd></div>
        <div>
          <dt>Fin prévue</dt>
          <dd><c:out value="${empty task.dueDateFormatted ? '—' : task.dueDateFormatted}"/>
            <c:if test="${task.overdue}"><span class="late">en retard de <c:out value="${task.delayDays}"/> j</span></c:if></dd>
        </div>
        <c:if test="${task.status.name() eq 'DONE'}">
          <div>
            <dt>Terminée le</dt>
            <dd><c:out value="${empty task.completedDateFormatted ? '—' : task.completedDateFormatted}"/>
              <c:if test="${task.delayDays > 0}"><span class="late">+<c:out value="${task.delayDays}"/> j</span></c:if></dd>
          </div>
        </c:if>
        <div><dt>Estimation</dt><dd><c:out value="${empty task.estimatedHours ? '—' : task.estimatedHours.toString().concat(' h')}"/></dd></div>
        <div><dt>Avancement <t:help text="Calculé à partir des étapes cochées (2 étapes sur 3 = 66 %). 100 % si la tâche est terminée."/></dt><dd><progress max="100" value="${task.progress}"></progress> <c:out value="${task.progress}"/> %</dd></div>
      </dl>

      <form class="inline-form" method="post" action="${ctx}/task">
        <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
        <input type="hidden" name="action" value="set-status">
        <input type="hidden" name="id" value="${task.id}">
        <label for="quick-status">Statut <t:help text="Changement rapide du statut. En passant à Terminée, la date de fin réelle est enregistrée ; en rouvrant la tâche, elle est effacée."/></label>
        <select id="quick-status" name="status">
          <c:forEach var="s" items="${statuses}">
            <option value="${s}"<c:if test="${task.status eq s}"> selected</c:if>><c:out value="${s.label}"/></option>
          </c:forEach>
        </select>
        <button type="submit">Changer</button>
      </form>
    </section>
  </c:if>

  <section class="card">
    <h2><c:out value="${isEdit ? 'Modifier la tâche' : 'Détails'}"/></h2>
    <form method="post" action="${ctx}/task">
      <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
      <input type="hidden" name="action" value="save">
      <c:if test="${isEdit}"><input type="hidden" name="id" value="${task.id}"></c:if>

      <label for="t-title">Titre <t:help text="Intitulé court de la tâche (100 caractères maximum)."/></label>
      <input id="t-title" name="title" type="text" required maxlength="100" value="<c:out value='${form.title}'/>">

      <label for="t-desc">Description <t:help text="Détails, consignes, liens utiles (2000 caractères maximum). Facultatif."/></label>
      <textarea id="t-desc" name="description" rows="4" maxlength="2000"><c:out value="${form.description}"/></textarea>

      <div class="form-grid">
        <div>
          <label for="t-project">Projet <t:help text="Rattache la tâche à un projet. Sans projet, la tâche apparaît quand même dans l'agenda."/></label>
          <select id="t-project" name="project">
            <option value="">— Aucun —</option>
            <c:forEach var="p" items="${projects}">
              <option value="${p.id}"<c:if test="${form.projectId eq p.id}"> selected</c:if>><c:out value="${p.name}"/></option>
            </c:forEach>
          </select>
        </div>
        <div>
          <label for="t-status">Statut <t:help text="À faire, En cours, Bloquée (en attente d'un élément) ou Terminée."/></label>
          <select id="t-status" name="status">
            <c:forEach var="s" items="${statuses}">
              <option value="${s}"<c:if test="${form.status eq s}"> selected</c:if>><c:out value="${s.label}"/></option>
            </c:forEach>
          </select>
        </div>
        <div>
          <label for="t-priority">Priorité <t:help text="Basse, normale, haute ou urgente : sert au tri et à repérer l'important."/></label>
          <select id="t-priority" name="priority">
            <c:forEach var="pr" items="${priorities}">
              <option value="${pr}"<c:if test="${form.priority eq pr}"> selected</c:if>><c:out value="${pr.label}"/></option>
            </c:forEach>
          </select>
        </div>
        <div>
          <label for="t-start">Début <t:help text="Date de commencement prévue. Elle apparaît dans l'agenda."/></label>
          <input id="t-start" name="startDate" type="date" value="<c:out value='${form.startDate}'/>">
        </div>
        <div>
          <label for="t-due">Fin prévue <t:help text="Échéance prévue. Elle apparaît dans l'agenda ; une fois dépassée, la tâche non terminée est en retard. Ne peut pas précéder le début."/></label>
          <input id="t-due" name="dueDate" type="date" value="<c:out value='${form.dueDate}'/>">
        </div>
        <div>
          <label for="t-hours">Estimation (heures) <t:help text="Charge de travail estimée, en heures entières (0 à 10 000). Facultatif."/></label>
          <input id="t-hours" name="estimatedHours" type="number" min="0" max="10000" step="1" value="<c:out value='${form.estimatedHours}'/>">
        </div>
      </div>
      <button type="submit">Enregistrer</button>
    </form>
  </section>

  <c:if test="${isEdit}">
    <section class="card">
      <h2>Étapes <t:help text="Découpez la tâche en étapes ayant chacune une échéance facultative. Cocher les étapes fait avancer la tâche ; les échéances apparaissent dans l'agenda."/> <span class="muted">(<c:out value="${task.stepsDone}"/>/<c:out value="${task.stepsTotal}"/>)</span></h2>

      <c:if test="${not empty stepError}">
        <p class="alert" role="alert"><c:out value="${stepError}"/></p>
      </c:if>

      <c:choose>
        <c:when test="${empty steps}"><p class="muted">Aucune étape. Découpez la tâche pour suivre son avancement.</p></c:when>
        <c:otherwise>
          <ul class="steps">
            <c:forEach var="step" items="${steps}">
              <li class="${step.done ? 'done' : ''}">
                <form class="inline" method="post" action="${ctx}/task">
                  <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                  <input type="hidden" name="action" value="step-toggle">
                  <input type="hidden" name="id" value="${task.id}">
                  <input type="hidden" name="step" value="${step.id}">
                  <button type="submit" class="check-btn" aria-label="${step.done ? 'Marquer comme à faire' : 'Marquer comme terminée'}"><c:out value="${step.done ? '☑' : '☐'}"/></button>
                </form>
                <span class="step-title"><c:out value="${step.title}"/></span>
                <c:if test="${not empty step.dueDateFormatted}">
                  <span class="muted"><c:out value="${step.dueDateFormatted}"/></span>
                  <c:if test="${step.overdue}"><span class="late">en retard</span></c:if>
                </c:if>
                <form class="inline" method="post" action="${ctx}/task">
                  <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                  <input type="hidden" name="action" value="step-delete">
                  <input type="hidden" name="id" value="${task.id}">
                  <input type="hidden" name="step" value="${step.id}">
                  <button type="submit" class="link danger-link">Retirer</button>
                </form>
              </li>
            </c:forEach>
          </ul>
        </c:otherwise>
      </c:choose>

      <form class="inline-form" method="post" action="${ctx}/task">
        <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
        <input type="hidden" name="action" value="step-add">
        <input type="hidden" name="id" value="${task.id}">
        <label for="s-title">Nouvelle étape <t:help text="Titre de l'étape (100 caractères maximum)."/></label>
        <input id="s-title" name="stepTitle" type="text" required maxlength="100" value="<c:out value='${param.stepTitle}'/>">
        <label for="s-due">Échéance <t:help text="Date prévue pour cette étape. Facultative ; elle apparaît dans l'agenda."/></label>
        <input id="s-due" name="stepDue" type="date" value="<c:out value='${param.stepDue}'/>">
        <button type="submit">Ajouter</button>
      </form>
    </section>

    <details class="card">
      <summary>Supprimer la tâche</summary>
      <form method="post" action="${ctx}/task">
        <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
        <input type="hidden" name="action" value="delete">
        <input type="hidden" name="id" value="${task.id}">
        <button type="submit" class="danger">Supprimer définitivement cette tâche et ses étapes</button>
      </form>
    </details>
  </c:if>
</main>
<%@ include file="/WEB-INF/jspf/footer.jspf" %>
