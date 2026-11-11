<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="pageTitle" value="Projets"/>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<main class="page">
  <div class="page-head"><h1>Projets <t:help text="Un projet regroupe des tâches liées à un même objectif. Il a un statut, une couleur et des dates, et affiche l'avancement de ses tâches."/></h1></div>

  <c:if test="${not empty error}">
    <p class="alert" role="alert"><c:out value="${error}"/></p>
  </c:if>

  <details class="card"<c:if test="${not empty error}"> open</c:if>>
    <summary>+ Nouveau projet</summary>
    <t:projectForm action="create" target="${ctx}/projects" colors="${colors}" statuses="${projectStatuses}"/>
  </details>

  <section class="card">
    <c:choose>
      <c:when test="${empty projects}">
        <p class="muted">Aucun projet pour le moment.</p>
      </c:when>
      <c:otherwise>
        <div class="table-wrap">
          <table>
            <thead><tr><th>Projet</th><th>Statut</th><th>Début</th><th>Fin prévue</th><th>Avancement</th></tr></thead>
            <tbody>
              <c:forEach var="p" items="${projects}">
                <tr class="${p.overdue ? 'overdue' : ''}">
                  <td><a class="chip ${p.color.cssClass}" href="${ctx}/project?id=${p.id}"><c:out value="${p.name}"/></a></td>
                  <td><c:out value="${p.status.label}"/></td>
                  <td><c:out value="${p.startDateFormatted}"/></td>
                  <td><c:out value="${p.dueDateFormatted}"/><c:if test="${p.overdue}"> <span class="late">en retard</span></c:if></td>
                  <td class="nowrap"><progress max="100" value="${p.progress}"></progress>
                    <span class="muted"><c:out value="${p.doneCount}"/>/<c:out value="${p.taskCount}"/></span></td>
                </tr>
              </c:forEach>
            </tbody>
          </table>
        </div>
      </c:otherwise>
    </c:choose>
  </section>
</main>
<%@ include file="/WEB-INF/jspf/footer.jspf" %>
