<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="pageTitle" value="Journal des modifications"/>
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<main class="page">
  <div class="page-head">
    <h1>Journal des modifications
      <t:help text="Liste des versions de l'application : ce qui a été ajouté, modifié, corrigé, et les évolutions de sécurité. La version la plus récente est en haut."/>
    </h1>
    <span class="muted">Version installée : <strong>v<c:out value="${applicationScope.appVersion}"/></strong></span>
  </div>

  <c:choose>
    <c:when test="${empty releases}">
      <section class="card"><p class="muted">Le journal des modifications n'est pas disponible dans cette installation.</p></section>
    </c:when>
    <c:otherwise>
      <c:forEach var="release" items="${releases}" varStatus="loop">
        <section class="card release">
          <h2>
            Version <c:out value="${release.version}"/>
            <c:if test="${not empty release.date}"><span class="muted"> — <c:out value="${release.date}"/></span></c:if>
            <c:if test="${release.version eq applicationScope.appVersion}"><span class="badge st-done">installée</span></c:if>
          </h2>
          <c:forEach var="note" items="${release.notes}"><p class="release-note"><c:out value="${note}"/></p></c:forEach>
          <c:forEach var="section" items="${release.sections}">
            <h3><c:out value="${section.title}"/></h3>
            <ul class="changes">
              <c:forEach var="item" items="${section.items}"><li><c:out value="${item}"/></li></c:forEach>
            </ul>
          </c:forEach>
        </section>
      </c:forEach>
    </c:otherwise>
  </c:choose>
</main>
<%@ include file="/WEB-INF/jspf/footer.jspf" %>
