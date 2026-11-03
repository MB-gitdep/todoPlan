<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="${errorTitle}"/>
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<main class="page narrow"><section class="card">
  <h1><c:out value="${errorStatus}"/> – <c:out value="${errorTitle}"/></h1>
  <p><c:out value="${errorMessage}"/></p>
  <%-- Numéro d'incident : présent uniquement pour les erreurs serveur (5xx) --%>
  <c:if test="${not empty incidentId}">
    <p class="muted">Numéro d'incident : <code><c:out value="${incidentId}"/></code></p>
  </c:if>
  <p><a href="${pageContext.request.contextPath}/">Retour à l'accueil</a></p>
</section></main>
<%@ include file="/WEB-INF/jspf/footer.jspf" %>
