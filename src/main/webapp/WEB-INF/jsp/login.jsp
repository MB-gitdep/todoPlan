<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Connexion"/>
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<main class="page narrow"><section class="card login-card">
  <c:if test="${app.logoPresent}">
    <img class="login-logo" src="${pageContext.request.contextPath}/brand/logo?v=${app.logoVersion}" alt="">
  </c:if>
  <h1 class="login-title"><c:out value="${app.name}"/></h1>
  <c:if test="${not empty app.loginMessage}">
    <p class="muted login-message"><c:out value="${app.loginMessage}"/></p>
  </c:if>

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
