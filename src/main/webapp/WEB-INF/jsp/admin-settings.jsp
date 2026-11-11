<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Paramètres"/>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<main class="page">
  <div class="page-head">
    <h1>Paramètres</h1>
    <a class="button secondary" href="${ctx}/help#administration">Aide sur les paramètres</a>
  </div>
  <p class="muted">Réservé aux administrateurs. Les changements s'appliquent immédiatement à tous les utilisateurs.</p>

  <c:if test="${param.saved eq '1' and empty error}">
    <p class="notice" role="status">Modifications enregistrées.</p>
  </c:if>
  <c:if test="${not empty error}">
    <p class="alert" role="alert"><c:out value="${error}"/> <strong>Rien n'a été enregistré.</strong></p>
  </c:if>

  <%-- ===== Logo et icône ===== --%>
  <section class="card">
    <h2>Logo et icône du site</h2>
    <p class="muted">Formats acceptés : PNG, JPEG, GIF, WebP ou ICO, 512 Ko maximum. Le format est vérifié sur le contenu du fichier.</p>
    <div class="asset-grid">
      <c:forEach var="asset" items="${['logo', 'favicon']}">
        <div class="asset-box">
          <h3><c:out value="${asset eq 'logo' ? 'Logo' : 'Icône de l’onglet (favicon)'}"/></h3>
          <p class="muted"><c:out value="${asset eq 'logo' ? 'Affiché dans l’en-tête et sur la page de connexion. Idéal : fond transparent, hauteur d’environ 64 px.' : 'Petite image affichée dans l’onglet du navigateur. Idéal : carré, 32 à 64 px.'}"/></p>
          <c:set var="present" value="${asset eq 'logo' ? current.logoPresent : current.faviconPresent}"/>
          <c:set var="assetVersion" value="${asset eq 'logo' ? current.logoVersion : current.faviconVersion}"/>
          <c:choose>
            <c:when test="${present}">
              <img class="asset-preview" src="${ctx}/brand/${asset}?v=${assetVersion}" alt="Aperçu actuel">
            </c:when>
            <c:otherwise>
              <p class="muted"><em><c:out value="${asset eq 'logo' ? 'Aucun logo : seul le nom est affiché.' : 'Icône par défaut utilisée.'}"/></em></p>
            </c:otherwise>
          </c:choose>
          <form method="post" action="${ctx}/admin/settings" enctype="multipart/form-data">
            <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
            <input type="hidden" name="action" value="asset-upload">
            <input type="hidden" name="asset" value="${asset}">
            <label for="file-${asset}" class="sr-only">Fichier image</label>
            <input id="file-${asset}" type="file" name="file" accept="image/png,image/jpeg,image/gif,image/webp,image/x-icon" required>
            <button type="submit">Envoyer</button>
          </form>
          <c:if test="${present}">
            <form method="post" action="${ctx}/admin/settings">
              <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
              <input type="hidden" name="action" value="asset-delete">
              <input type="hidden" name="asset" value="${asset}">
              <button type="submit" class="danger">Retirer l'image</button>
            </form>
          </c:if>
        </div>
      </c:forEach>
    </div>
  </section>

  <%-- ===== Préréglages de couleurs ===== --%>
  <section class="card">
    <h2>Préréglages de couleurs</h2>
    <p class="muted">Applique d'un clic un jeu complet de couleurs (et le mode sombre ou clair). Vous pouvez ensuite ajuster chaque couleur ci-dessous.</p>
    <div class="presets">
      <c:forEach var="preset" items="${presets}">
        <form method="post" action="${ctx}/admin/settings">
          <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
          <input type="hidden" name="action" value="preset">
          <input type="hidden" name="preset" value="${preset}">
          <button type="submit" class="preset-btn"><span class="pv pv-${preset.name().toLowerCase()}"></span><c:out value="${preset.label}"/></button>
        </form>
      </c:forEach>
    </div>
  </section>

  <%-- ===== Tous les réglages, générés depuis le catalogue Setting ===== --%>
  <form method="post" action="${ctx}/admin/settings">
    <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
    <input type="hidden" name="action" value="save">

    <c:forEach var="group" items="${groups}">
      <section class="card">
        <h2><c:out value="${group.key.label}"/></h2>
        <div class="${group.key.name() eq 'COLORS' ? 'color-grid' : 'settings-grid'}">
          <c:forEach var="s" items="${group.value}">
            <div class="setting">
              <c:choose>
                <c:when test="${s.type.name() eq 'BOOL'}">
                  <label class="check" for="set-${s.key}">
                    <input id="set-${s.key}" type="checkbox" name="${s.inputName}" value="true"<c:if test="${form[s.key] eq 'true'}"> checked</c:if>>
                    <c:out value="${s.label}"/>
                  </label>
                </c:when>
                <c:otherwise>
                  <label for="set-${s.key}"><c:out value="${s.label}"/></label>
                  <c:choose>
                    <c:when test="${s.type.name() eq 'COLOR'}">
                      <input id="set-${s.key}" type="color" name="${s.inputName}" value="<c:out value='${form[s.key]}'/>">
                    </c:when>
                    <c:when test="${s.type.name() eq 'INT'}">
                      <input id="set-${s.key}" type="number" name="${s.inputName}" min="${s.min}" max="${s.max}" step="1" value="<c:out value='${form[s.key]}'/>">
                    </c:when>
                    <c:when test="${s.type.name() eq 'CHOICE'}">
                      <select id="set-${s.key}" name="${s.inputName}">
                        <c:forEach var="option" items="${s.options}">
                          <option value="<c:out value='${option.value}'/>"<c:if test="${form[s.key] eq option.value}"> selected</c:if>><c:out value="${option.label}"/></option>
                        </c:forEach>
                      </select>
                    </c:when>
                    <c:otherwise>
                      <input id="set-${s.key}" type="text" name="${s.inputName}" maxlength="${s.type.name() eq 'TEXT' ? s.max : 60}" value="<c:out value='${form[s.key]}'/>">
                    </c:otherwise>
                  </c:choose>
                </c:otherwise>
              </c:choose>
              <%-- Aide toujours visible ici (indépendante du réglage « icônes d'aide ») --%>
              <p class="muted setting-help"><c:out value="${s.help}"/></p>
            </div>
          </c:forEach>
        </div>
      </section>
    </c:forEach>

    <button type="submit" class="save-all">Enregistrer tous les réglages</button>
  </form>

  <details class="card reset-box">
    <summary>Revenir aux valeurs par défaut</summary>
    <p>Tous les réglages ci-dessus reviennent à leurs valeurs d'origine (nom, couleurs, limites...). Le logo et l'icône téléversés sont conservés : retirez-les ci-dessus si besoin.</p>
    <form method="post" action="${ctx}/admin/settings">
      <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
      <input type="hidden" name="action" value="reset">
      <button type="submit" class="danger">Réinitialiser les réglages</button>
    </form>
  </details>
</main>
<%@ include file="/WEB-INF/jspf/footer.jspf" %>
