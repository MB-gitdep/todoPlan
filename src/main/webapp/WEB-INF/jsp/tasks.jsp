<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="pageTitle" value="Tâches"/>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<main class="page">
  <div class="page-head">
    <h1>Tâches</h1>
    <a class="button" href="${ctx}/task">+ Nouvelle tâche</a>
  </div>

  <%-- Filtres : simple formulaire GET (aucun JavaScript) --%>
  <form class="card filters" method="get" action="${ctx}/tasks">
    <div class="form-grid">
      <div>
        <label for="f-q">Recherche</label>
        <input id="f-q" name="q" type="text" maxlength="100" value="<c:out value='${filter.query}'/>">
      </div>
      <div>
        <label for="f-project">Projet</label>
        <select id="f-project" name="project">
          <option value="">Tous</option>
          <option value="none"<c:if test="${projectParam eq 'none'}"> selected</c:if>>Sans projet</option>
          <c:forEach var="p" items="${projects}">
            <option value="${p.id}"<c:if test="${filter.projectId eq p.id}"> selected</c:if>><c:out value="${p.name}"/></option>
          </c:forEach>
        </select>
      </div>
      <div>
        <label for="f-status">Statut</label>
        <select id="f-status" name="status">
          <option value="">Tous</option>
          <c:forEach var="s" items="${statuses}">
            <option value="${s}"<c:if test="${filter.status eq s}"> selected</c:if>><c:out value="${s.label}"/></option>
          </c:forEach>
        </select>
      </div>
      <div>
        <label for="f-priority">Priorité</label>
        <select id="f-priority" name="priority">
          <option value="">Toutes</option>
          <c:forEach var="pr" items="${priorities}">
            <option value="${pr}"<c:if test="${filter.priority eq pr}"> selected</c:if>><c:out value="${pr.label}"/></option>
          </c:forEach>
        </select>
      </div>
      <div>
        <label for="f-sort">Tri</label>
        <select id="f-sort" name="sort">
          <c:forEach var="so" items="${sorts}">
            <option value="${so}"<c:if test="${filter.sort eq so}"> selected</c:if>><c:out value="${so.label}"/></option>
          </c:forEach>
        </select>
      </div>
    </div>
    <div class="checks">
      <label class="check"><input type="checkbox" name="late" value="1"<c:if test="${filter.overdueOnly}"> checked</c:if>> En retard seulement</label>
      <label class="check"><input type="checkbox" name="hidedone" value="1"<c:if test="${filter.hideDone}"> checked</c:if>> Masquer les terminées</label>
    </div>
    <button type="submit">Filtrer</button>
    <a class="button secondary" href="${ctx}/tasks">Réinitialiser</a>
  </form>

  <section class="card">
    <p class="muted"><c:out value="${tasks.size()}"/> tâche(s)</p>
    <t:taskTable items="${tasks}"/>
  </section>
</main>
<%@ include file="/WEB-INF/jspf/footer.jspf" %>
