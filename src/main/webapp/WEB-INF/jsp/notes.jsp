<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Mes notes"/>
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<main class="card">
  <h1>Mes notes</h1>

  <c:if test="${not empty error}">
    <p class="alert" role="alert"><c:out value="${error}"/></p>
  </c:if>

  <%-- Formulaire d'ajout : les valeurs saisies sont conservées en cas d'erreur --%>
  <form method="post" action="${pageContext.request.contextPath}/notes">
    <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
    <input type="hidden" name="action" value="create">

    <label for="title">Titre</label>
    <input id="title" name="title" type="text" required maxlength="100"
           value="<c:out value='${param.title}'/>">

    <label for="content">Contenu</label>
    <textarea id="content" name="content" rows="4" maxlength="2000"><c:out value="${param.content}"/></textarea>

    <button type="submit">Ajouter la note</button>
  </form>

  <h2>Liste</h2>
  <c:choose>
    <c:when test="${empty notes}">
      <p class="muted">Aucune note pour le moment.</p>
    </c:when>
    <c:otherwise>
      <ul class="notes">
        <c:forEach var="note" items="${notes}">
          <li>
            <div class="note-head">
              <strong><c:out value="${note.title}"/></strong>
              <span class="muted"><c:out value="${note.createdAtFormatted}"/></span>
            </div>
            <p class="note-content"><c:out value="${note.content}"/></p>
            <form class="inline" method="post" action="${pageContext.request.contextPath}/notes">
              <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
              <input type="hidden" name="action" value="delete">
              <input type="hidden" name="id" value="<c:out value='${note.id}'/>">
              <button type="submit" class="danger">Supprimer</button>
            </form>
          </li>
        </c:forEach>
      </ul>
    </c:otherwise>
  </c:choose>
</main>
<%@ include file="/WEB-INF/jspf/footer.jspf" %>
