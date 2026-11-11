<%--
  Formulaire de projet (création et modification).
  Attributs : action ("create" ou "update"), project (Project, absent pour une création),
  colors et statuses (listes d'énumérations fournies par la servlet), target (URL d'envoi).
  En cas d'erreur de validation, la saisie de l'utilisateur (param.*) est réaffichée.
--%>
<%@ tag body-content="empty" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ attribute name="action" required="true" type="java.lang.String" %>
<%@ attribute name="target" required="true" type="java.lang.String" %>
<%@ attribute name="colors" required="true" type="java.lang.Object" %>
<%@ attribute name="statuses" required="true" type="java.lang.Object" %>
<%@ attribute name="project" required="false" type="fr.exemple.todoplan.model.Project" %>
<c:set var="redo" value="${not empty error}"/>
<c:set var="vName" value="${redo ? param.name : (empty project ? '' : project.name)}"/>
<c:set var="vDesc" value="${redo ? param.description : (empty project ? '' : project.description)}"/>
<c:set var="vStatus" value="${redo ? param.status : (empty project ? 'ACTIVE' : project.status)}"/>
<c:set var="vColor" value="${redo ? param.color : (empty project ? 'CYAN' : project.color)}"/>
<c:set var="vStart" value="${redo ? param.startDate : (empty project ? '' : project.startDateIso)}"/>
<c:set var="vDue" value="${redo ? param.dueDate : (empty project ? '' : project.dueDateIso)}"/>
<form method="post" action="${target}">
  <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
  <input type="hidden" name="action" value="${action}">
  <c:if test="${not empty project}"><input type="hidden" name="id" value="${project.id}"></c:if>

  <label for="p-name-${action}">Nom <t:help text="Nom court du projet (100 caractères maximum)."/></label>
  <input id="p-name-${action}" name="name" type="text" required maxlength="100" value="<c:out value='${vName}'/>">

  <label for="p-desc-${action}">Description <t:help text="Objectif, contexte, liens utiles (2000 caractères maximum). Facultatif."/></label>
  <textarea id="p-desc-${action}" name="description" rows="3" maxlength="2000"><c:out value="${vDesc}"/></textarea>

  <div class="form-grid">
    <div>
      <label for="p-status-${action}">Statut <t:help text="Actif : en cours. En pause : suspendu. Terminé : achevé. Archivé : conservé pour mémoire, absent du tableau de bord."/></label>
      <select id="p-status-${action}" name="status">
        <c:forEach var="s" items="${statuses}">
          <option value="${s}"<c:if test="${s eq vStatus}"> selected</c:if>><c:out value="${s.label}"/></option>
        </c:forEach>
      </select>
    </div>
    <div>
      <label for="p-color-${action}">Couleur <t:help text="Repère visuel du projet dans les listes et dans l'agenda."/></label>
      <select id="p-color-${action}" name="color">
        <c:forEach var="c" items="${colors}">
          <option value="${c}"<c:if test="${c eq vColor}"> selected</c:if>><c:out value="${c.label}"/></option>
        </c:forEach>
      </select>
    </div>
    <div>
      <label for="p-start-${action}">Début <t:help text="Date de début prévue du projet. Facultative."/></label>
      <input id="p-start-${action}" name="startDate" type="date" value="<c:out value='${vStart}'/>">
    </div>
    <div>
      <label for="p-due-${action}">Fin prévue <t:help text="Date de fin prévue. Une fois dépassée, le projet est signalé en retard tant qu'il n'est ni terminé ni archivé."/></label>
      <input id="p-due-${action}" name="dueDate" type="date" value="<c:out value='${vDue}'/>">
    </div>
  </div>
  <button type="submit"><c:choose><c:when test="${action eq 'create'}">Créer le projet</c:when><c:otherwise>Enregistrer</c:otherwise></c:choose></button>
</form>
