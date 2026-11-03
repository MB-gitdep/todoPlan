<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Connexion"/>
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<main class="page narrow"><section class="card">
  <h1>Connexion</h1>

  <c:if test="${not empty error}">
    <p class="alert" role="alert"><c:out value="${error}"/></p>
  </c:if>

  <form method="post" action="${pageContext.request.contextPath}/login">
    <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">

    <label for="username">Identifiant</label>
    <input id="username" name="username" type="text" required maxlength="50"
           autocomplete="username" autofocus value="<c:out value='${param.username}'/>">

    <label for="password">Mot de passe</label>
    <input id="password" name="password" type="password" required maxlength="128"
           autocomplete="current-password">

    <button type="submit">Se connecter</button>
  </form>
</section></main>
<%@ include file="/WEB-INF/jspf/footer.jspf" %>
