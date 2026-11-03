<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Utilisateurs"/>
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<main class="page"><section class="card">
  <h1>Utilisateurs</h1>
  <p class="muted">Lecture seule. Création / réinitialisation : <code>scripts/create-user.sh</code>.</p>
  <div class="table-wrap">
    <table>
      <thead>
        <tr><th>Identifiant</th><th>Rôle</th><th>Actif</th><th>Créé le</th></tr>
      </thead>
      <tbody>
        <c:forEach var="u" items="${users}">
          <tr>
            <td><c:out value="${u.username}"/></td>
            <td><c:out value="${u.role}"/></td>
            <td><c:out value="${u.enabled ? 'oui' : 'non'}"/></td>
            <td><c:out value="${u.createdAtFormatted}"/></td>
          </tr>
        </c:forEach>
      </tbody>
    </table>
  </div>
</section></main>
<%@ include file="/WEB-INF/jspf/footer.jspf" %>
