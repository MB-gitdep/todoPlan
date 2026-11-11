<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="pageTitle" value="Agenda"/>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<%-- Fragment d'URL conservant le filtre de projet (valeur numérique issue de la servlet) --%>
<c:set var="pq" value="${empty projectId ? '' : '&amp;project='}${empty projectId ? '' : projectId}"/>
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<main class="page">
  <div class="page-head">
    <h1>Agenda <t:help text="Chaque tâche apparaît à sa date de début (Début) et à sa fin prévue (Fin prévue) ; chaque étape à son échéance (Étape). Cliquez sur un élément pour ouvrir la tâche. Couleur = projet ; barré = terminé ; contour rouge = en retard."/></h1>
    <span><a class="button secondary" href="${ctx}/agenda.ics">Exporter (.ics)</a> <t:help text="Télécharge toutes vos dates dans un fichier .ics, à importer dans un autre agenda (Thunderbird, Google Agenda, Outlook...). Photographie à l'instant du téléchargement."/></span>
  </div>

  <section class="card agenda-bar">
    <div class="agenda-nav">
      <a class="button secondary" href="${ctx}/agenda?view=${agenda.type.param}&amp;date=${agenda.previous}${pq}" aria-label="Période précédente">←</a>
      <a class="button secondary" href="${ctx}/agenda?view=${agenda.type.param}&amp;date=${today}${pq}">Aujourd'hui</a>
      <a class="button secondary" href="${ctx}/agenda?view=${agenda.type.param}&amp;date=${agenda.next}${pq}" aria-label="Période suivante">→</a>
      <strong class="agenda-title"><c:out value="${agenda.title}"/></strong>
    </div>
    <div class="agenda-nav">
      <c:forEach var="vt" items="${viewTypes}">
        <a class="button ${vt eq agenda.type ? '' : 'secondary'}" href="${ctx}/agenda?view=${vt.param}&amp;date=${agenda.anchor}${pq}"><c:out value="${vt.label}"/></a>
      </c:forEach>
      <form class="inline-form" method="get" action="${ctx}/agenda">
        <input type="hidden" name="view" value="${agenda.type.param}">
        <input type="hidden" name="date" value="${agenda.anchor}">
        <label for="a-project" class="sr-only">Projet</label>
        <select id="a-project" name="project">
          <option value="">Tous les projets</option>
          <c:forEach var="p" items="${projects}">
            <option value="${p.id}"<c:if test="${projectId eq p.id}"> selected</c:if>><c:out value="${p.name}"/></option>
          </c:forEach>
        </select>
        <button type="submit">Filtrer</button>
      </form>
    </div>
  </section>

  <p class="legend">
    <span class="event ev-start c-none">Début</span>
    <span class="event ev-step c-none">Étape</span>
    <span class="event ev-due c-none">Fin prévue</span>
  </p>

  <section class="agenda-grid ${agenda.type eq 'WEEK' ? 'agenda-week' : 'agenda-month'}">
    <c:forTokens var="dow" items="Lun,Mar,Mer,Jeu,Ven,Sam,Dim" delims=","><div class="dow"><c:out value="${dow}"/></div></c:forTokens>
    <c:forEach var="week" items="${agenda.weeks}">
      <c:forEach var="day" items="${week}">
        <div class="day ${day.inPeriod ? '' : 'out'} ${day.today ? 'today' : ''} ${day.weekend ? 'weekend' : ''} ${empty day.events ? 'no-events' : ''}">
          <div class="day-head">
            <span class="day-num"><c:out value="${day.dayOfMonth}"/></span>
            <span class="day-label"><c:out value="${day.label}"/></span>
          </div>
          <c:forEach var="ev" items="${day.events}">
            <a class="event ${ev.type.cssClass} ${ev.colorClass} ${ev.done ? 'done' : ''} ${ev.overdue ? 'late-event' : ''}"
               href="${ctx}/task?id=${ev.taskId}"
               title="<c:out value='${ev.type.label} : ${ev.title}'/>"><span class="ev-type"><c:out value="${ev.type.label}"/></span> <c:out value="${ev.title}"/></a>
          </c:forEach>
        </div>
      </c:forEach>
    </c:forEach>
  </section>
</main>
<%@ include file="/WEB-INF/jspf/footer.jspf" %>
