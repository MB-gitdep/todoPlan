<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="pageTitle" value="Tableau de bord"/>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<main class="page">
  <div class="page-head">
    <h1>Tableau de bord <t:help text="Vue d'ensemble de votre travail. Cliquez sur un compteur pour afficher les tâches correspondantes."/></h1>
    <a class="button" href="${ctx}/task">+ Nouvelle tâche</a>
  </div>

  <section class="stats">
    <a class="stat" href="${ctx}/tasks?status=TODO"><strong><c:out value="${stats.todo}"/></strong><span>À faire</span></a>
    <a class="stat" href="${ctx}/tasks?status=IN_PROGRESS"><strong><c:out value="${stats.inProgress}"/></strong><span>En cours</span></a>
    <a class="stat" href="${ctx}/tasks?status=BLOCKED"><strong><c:out value="${stats.blocked}"/></strong><span>Bloquées</span></a>
    <a class="stat ${stats.overdue > 0 ? 'stat-alert' : ''}" href="${ctx}/tasks?late=1"><strong><c:out value="${stats.overdue}"/></strong><span>En retard</span></a>
    <a class="stat" href="${ctx}/tasks?status=DONE"><strong><c:out value="${stats.done}"/></strong><span>Terminées</span></a>
  </section>

  <c:if test="${not empty lateTasks}">
    <section class="card">
      <h2>En retard <t:help text="Tâches non terminées dont la fin prévue est dépassée."/></h2>
      <t:taskTable items="${lateTasks}"/>
    </section>
  </c:if>

  <section class="card">
    <h2>À échéance dans les <c:out value="${upcomingDays}"/> prochains jours <t:help text="Tâches non terminées dont la fin prévue tombe prochainement. La durée est réglable par l'administrateur."/></h2>
    <t:taskTable items="${upcomingTasks}"/>
  </section>

  <section class="card">
    <h2>Projets en cours <t:help text="Projets actifs ou en pause, avec le nombre de tâches terminées sur le total."/></h2>
    <c:choose>
      <c:when test="${empty projects}">
        <p class="muted">Aucun projet en cours. <a href="${ctx}/projects">Créer un projet</a></p>
      </c:when>
      <c:otherwise>
        <ul class="project-list">
          <c:forEach var="p" items="${projects}">
            <li class="${p.color.cssClass}">
              <a href="${ctx}/project?id=${p.id}"><c:out value="${p.name}"/></a>
              <progress max="100" value="${p.progress}"></progress>
              <span class="muted"><c:out value="${p.doneCount}"/>/<c:out value="${p.taskCount}"/> tâches</span>
              <c:if test="${p.overdue}"><span class="late">échéance dépassée</span></c:if>
            </li>
          </c:forEach>
        </ul>
      </c:otherwise>
    </c:choose>
  </section>
</main>
<%@ include file="/WEB-INF/jspf/footer.jspf" %>
