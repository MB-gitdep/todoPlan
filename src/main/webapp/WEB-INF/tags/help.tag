<%--
  Icône d'aide « ? » : une infobulle qui explique un champ ou une zone (au survol ou au clavier).
  Attribut : text (texte de l'explication).
  Masquée partout quand l'administrateur décoche « Icônes d'aide » dans les paramètres.
  Accessible : l'icône reçoit le focus au clavier (Tab) et le texte est aussi lu par les lecteurs d'écran.
--%>
<%@ tag body-content="empty" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ attribute name="text" required="true" type="java.lang.String" %>
<c:if test="${app.helpIcons}"><span class="help" tabindex="0" role="note" aria-label="Aide : <c:out value='${text}'/>"><span class="help-icon" aria-hidden="true">?</span><span class="help-text" role="tooltip"><c:out value="${text}"/></span></span></c:if>
