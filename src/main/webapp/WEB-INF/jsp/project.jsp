<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="pageTitle" value="${project.name}"/>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<main class="page">
  <div class="page-head">
    <h1><span class="dot ${project.color.cssClass}"></span> <c:out value="${project.name}"/></h1>
    <a class="button" href="${ctx}/task?project=${project.id}">+ Ajouter une tâche</a>
  </div>

  <c:if test="${not empty error}">
    <p class="alert" role="alert"><c:out value="${error}"/></p>
  </c:if>

  <section class="card">
    <dl class="facts">
      <div><dt>Statut</dt><dd><c:out value="${project.status.label}"/></dd></div>
      <div><dt>Début</dt><dd><c:out value="${empty project.startDateFormatted ? '—' : project.startDateFormatted}"/></dd></div>
      <div>
        <dt>Fin prévue</dt>
        <dd><c:out value="${empty project.dueDateFormatted ? '—' : project.dueDateFormatted}"/>
          <c:if test="${project.overdue}"><span class="late">en retard</span></c:if></dd>
      </div>
      <div>
        <dt>Avancement <t:help text="Tâches terminées sur nombre de tâches du projet."/></dt>
        <dd><progress max="100" value="${project.progress}"></progress>
          <c:out value="${project.doneCount}"/>/<c:out value="${project.taskCount}"/> tâches terminées</dd>
      </div>
    </dl>
    <c:if test="${not empty project.description}">
      <p class="note-content"><c:out value="${project.description}"/></p>
    </c:if>
  </section>

  <section class="card">
    <h2>Tâches du projet</h2>
    <t:taskTable items="${tasks}" showProject="false"/>
  </section>

  <details class="card"<c:if test="${not empty error}"> open</c:if>>
    <summary>Modifier le projet</summary>
    <t:projectForm action="update" target="${ctx}/project" colors="${colors}" statuses="${projectStatuses}" project="${project}"/>
  </details>

  <details class="card">
    <summary>Supprimer le projet</summary>
    <p>Les tâches du projet sont <strong>conservées</strong> (elles deviennent « sans projet »).</p>
    <form method="post" action="${ctx}/project">
      <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
      <input type="hidden" name="action" value="delete">
      <input type="hidden" name="id" value="${project.id}">
      <button type="submit" class="danger">Supprimer définitivement ce projet</button>
    </form>
  </details>
</main>
<%@ include file="/WEB-INF/jspf/footer.jspf" %>
