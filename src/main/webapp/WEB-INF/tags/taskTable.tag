<%--
  Tableau de tâches réutilisable (tableau de bord, liste des tâches, fiche projet).
  Attributs : items (liste de Task), showProject (booléen, vrai par défaut).
  Affichage uniquement : toutes les valeurs passent par <c:out>.
--%>
<%@ tag body-content="empty" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ attribute name="items" required="true" type="java.util.List" %>
<%@ attribute name="showProject" required="false" type="java.lang.Boolean" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:choose>
  <c:when test="${empty items}">
    <p class="muted">Aucune tâche.</p>
  </c:when>
  <c:otherwise>
    <div class="table-wrap">
      <table>
        <thead>
          <tr>
            <th>Tâche</th>
            <c:if test="${empty showProject or showProject}"><th>Projet</th></c:if>
            <th>Statut</th><th>Priorité</th><th>Début</th><th>Fin prévue</th><th>Avancement</th>
          </tr>
        </thead>
        <tbody>
          <c:forEach var="task" items="${items}">
            <tr class="${task.overdue ? 'overdue' : ''}">
              <td><a href="${ctx}/task?id=${task.id}"><c:out value="${task.title}"/></a></td>
              <c:if test="${empty showProject or showProject}">
                <td>
                  <c:choose>
                    <c:when test="${not empty task.projectId}">
                      <a class="chip ${task.projectColor.cssClass}" href="${ctx}/project?id=${task.projectId}"><c:out value="${task.projectName}"/></a>
                    </c:when>
                    <c:otherwise><span class="muted">—</span></c:otherwise>
                  </c:choose>
                </td>
              </c:if>
              <td><span class="badge ${task.status.cssClass}"><c:out value="${task.status.label}"/></span></td>
              <td><span class="badge ${task.priority.cssClass}"><c:out value="${task.priority.label}"/></span></td>
              <td><c:out value="${task.startDateFormatted}"/></td>
              <td>
                <c:out value="${task.dueDateFormatted}"/>
                <c:if test="${task.overdue}"><span class="late">en retard</span></c:if>
              </td>
              <td class="nowrap"><progress max="100" value="${task.progress}"></progress> <span class="muted"><c:out value="${task.progress}"/> %</span></td>
            </tr>
          </c:forEach>
        </tbody>
      </table>
    </div>
  </c:otherwise>
</c:choose>
