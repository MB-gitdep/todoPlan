<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Aide"/>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<main class="page doc">
  <div class="page-head">
    <h1>Documentation d'utilisation</h1>
    <a class="button secondary" href="${ctx}/changelog">Journal des modifications</a>
  </div>

  <nav class="card toc" aria-label="Sommaire">
    <strong>Sommaire</strong>
    <ol>
      <li><a href="#demarrer">Premiers pas</a></li>
      <li><a href="#tableau-de-bord">Tableau de bord</a></li>
      <li><a href="#projets">Projets</a></li>
      <li><a href="#taches">Tâches</a></li>
      <li><a href="#etapes">Étapes</a></li>
      <li><a href="#agenda">Agenda</a></li>
      <li><a href="#export">Exporter vers un autre agenda (.ics)</a></li>
      <li><a href="#compte">Compte, session et sécurité</a></li>
      <li><a href="#administration">Administration et paramètres</a></li>
      <li><a href="#faq">Questions fréquentes</a></li>
    </ol>
  </nav>

  <section class="card" id="demarrer">
    <h2>1. Premiers pas</h2>
    <p><strong><c:out value="${app.name}"/></strong> sert à planifier votre travail : vous créez des <strong>projets</strong>, vous y rattachez des
      <strong>tâches</strong> datées, vous découpez les tâches en <strong>étapes</strong>, et vous retrouvez toutes les échéances dans l'<strong>agenda</strong>.</p>
    <ul>
      <li>Le menu du haut donne accès au tableau de bord, aux projets, aux tâches et à l'agenda. Les données que vous créez ne sont visibles que par vous.</li>
      <li>Les petites icônes <span class="help-icon inline-icon" aria-hidden="true">?</span> expliquent les champs : passez la souris dessus ou naviguez-y au clavier (touche Tab).
        Un administrateur peut les masquer dans les paramètres.</li>
      <li>Pour démarrer : créez un projet, ajoutez-y une première tâche avec une date de début et une fin prévue, puis ouvrez l'agenda.</li>
    </ul>
  </section>

  <section class="card" id="tableau-de-bord">
    <h2>2. Tableau de bord</h2>
    <p>C'est la vue d'ensemble de votre travail :</p>
    <ul>
      <li><strong>Compteurs</strong> par statut (à faire, en cours, bloquées, terminées) et nombre de tâches <strong>en retard</strong>. Cliquez sur un compteur pour voir la liste correspondante.</li>
      <li><strong>En retard</strong> : tâches non terminées dont la fin prévue est dépassée.</li>
      <li><strong>À échéance</strong> : tâches non terminées dont la fin prévue tombe dans les <c:out value="${app.dueSoonDays}"/> prochains jours.</li>
      <li><strong>Projets en cours</strong> : projets actifs ou en pause, avec leur avancement.</li>
    </ul>
  </section>

  <section class="card" id="projets">
    <h2>3. Projets</h2>
    <p>Un projet regroupe des tâches liées à un même objectif.</p>
    <ul>
      <li><strong>Créer</strong> : menu <em>Projets</em> puis « + Nouveau projet ». Le nom est obligatoire ; la description, les dates, le statut et la couleur sont facultatifs.</li>
      <li><strong>Statut</strong> : <em>Actif</em> (en cours), <em>En pause</em> (suspendu), <em>Terminé</em> (achevé), <em>Archivé</em> (conservé pour mémoire, absent du tableau de bord).</li>
      <li><strong>Couleur</strong> : repère visuel du projet dans les listes et dans l'agenda.</li>
      <li><strong>Avancement</strong> : nombre de tâches terminées sur le nombre de tâches du projet. Si la fin prévue du projet est dépassée, il est signalé « en retard » tant qu'il n'est ni terminé ni archivé.</li>
      <li><strong>Modifier ou supprimer</strong> : depuis la fiche du projet. Supprimer un projet <strong>ne supprime pas ses tâches</strong> : elles deviennent « sans projet ».</li>
      <li>Limite : <c:out value="${app.limitProjects}"/> projets par utilisateur.</li>
    </ul>
  </section>

  <section class="card" id="taches">
    <h2>4. Tâches</h2>
    <p>Une tâche est une chose à faire, avec ses dates.</p>
    <table>
      <thead><tr><th>Champ</th><th>Rôle</th></tr></thead>
      <tbody>
        <tr><td>Titre, description</td><td>Intitulé (100 caractères) et détails (2000 caractères).</td></tr>
        <tr><td>Projet</td><td>Facultatif. Une tâche sans projet apparaît quand même dans l'agenda.</td></tr>
        <tr><td>Début</td><td>Date de commencement prévue. Elle apparaît dans l'agenda (« Début »).</td></tr>
        <tr><td>Fin prévue</td><td>Échéance prévue (« Fin prévue » dans l'agenda). Elle ne peut pas précéder le début.</td></tr>
        <tr><td>Estimation</td><td>Charge de travail en heures (facultatif).</td></tr>
        <tr><td>Priorité</td><td>Basse, normale, haute ou urgente : sert au tri et à repérer l'important.</td></tr>
        <tr><td>Statut</td><td><em>À faire</em>, <em>En cours</em>, <em>Bloquée</em> (en attente d'un élément) ou <em>Terminée</em>.</td></tr>
      </tbody>
    </table>
    <ul>
      <li><strong>Fin réelle</strong> : quand une tâche passe à « Terminée », la date du jour est enregistrée automatiquement ; si vous la rouvrez, elle est effacée.</li>
      <li><strong>Retard</strong> : une tâche non terminée dont la fin prévue est passée est marquée « en retard » avec le nombre de jours. Une tâche terminée après sa fin prévue affiche son dépassement.</li>
      <li><strong>Changer le statut rapidement</strong> : depuis la fiche de la tâche, bloc « Statut ».</li>
      <li><strong>Retrouver une tâche</strong> : menu <em>Tâches</em> — recherche dans les titres et descriptions, filtres par projet, statut, priorité, « en retard seulement », « masquer les terminées », et tri.</li>
      <li>Limite : <c:out value="${app.limitTasks}"/> tâches par utilisateur.</li>
    </ul>
  </section>

  <section class="card" id="etapes">
    <h2>5. Étapes</h2>
    <p>Une tâche se découpe en étapes, chacune avec sa propre échéance facultative.</p>
    <ul>
      <li>Ajoutez une étape depuis la fiche de la tâche (titre + échéance). Cochez-la (☐ → ☑) quand elle est faite ; « Retirer » la supprime.</li>
      <li><strong>Avancement de la tâche</strong> = étapes faites ÷ étapes totales (par exemple 2 sur 3 = 66 %). Sans étape : 0 % tant que la tâche n'est pas terminée, 100 % ensuite. Une tâche terminée est toujours à 100 %.</li>
      <li>Les échéances d'étapes apparaissent aussi dans l'agenda (« Étape »).</li>
      <li>Limite : <c:out value="${app.limitSteps}"/> étapes par tâche.</li>
    </ul>
  </section>

  <section class="card" id="agenda">
    <h2>6. Agenda</h2>
    <p>L'agenda rassemble toutes vos dates, en vue <strong>Mois</strong> ou <strong>Semaine</strong>.</p>
    <ul>
      <li>Trois types d'éléments : <strong>Début</strong> d'une tâche, <strong>Étape</strong> (échéance d'une étape) et <strong>Fin prévue</strong> d'une tâche. Cliquez sur un élément pour ouvrir la tâche.</li>
      <li>La <strong>couleur</strong> est celle du projet. Un élément <s>barré</s> est terminé ; un contour rouge signale un retard.</li>
      <li>Boutons <em>←</em> / <em>→</em> pour changer de période, <em>Aujourd'hui</em> pour revenir à la date du jour.</li>
      <li>Le filtre « Tous les projets » limite l'agenda à un seul projet.</li>
      <li>Sur téléphone, l'agenda s'affiche comme une liste des jours qui ont des éléments.</li>
    </ul>
  </section>

  <section class="card" id="export">
    <h2>7. Exporter vers un autre agenda (.ics)</h2>
    <p>Le bouton « Exporter (.ics) » de l'agenda télécharge toutes vos dates dans un fichier standard, à importer dans l'agenda de votre choix :</p>
    <ul>
      <li><strong>Google Agenda</strong> : Paramètres → Importer et exporter → Importer.</li>
      <li><strong>Thunderbird</strong> : Agenda → Importer.</li>
      <li><strong>Outlook</strong> : Fichier → Ouvrir et exporter → Importer/exporter → fichier iCalendar.</li>
    </ul>
    <p class="muted">L'export est une photographie à l'instant du téléchargement : il ne se met pas à jour tout seul. Refaites-le après des changements importants.</p>
  </section>

  <section class="card" id="compte">
    <h2>8. Compte, session et sécurité</h2>
    <ul>
      <li>Vos identifiants sont fournis par l'administrateur. Se déconnecter : lien « Déconnexion » en haut à droite.</li>
      <li>Votre session expire après <strong><c:out value="${app.sessionMinutes}"/> minutes</strong> d'inactivité : il suffit de vous reconnecter. Si une page affiche « Accès refusé ou session expirée », rechargez-la.</li>
      <li>Après <strong><c:out value="${app.maxAttempts}"/> échecs</strong> de connexion, la connexion est bloquée pendant <strong><c:out value="${app.lockMinutes}"/> minutes</strong> (protection contre les tentatives de devinette).</li>
      <li>En cas d'erreur technique, la page affiche un <strong>numéro d'incident</strong> : communiquez-le à l'administrateur, il retrouvera le détail dans les journaux.</li>
    </ul>
  </section>

  <section class="card" id="administration">
    <h2>9. Administration et paramètres</h2>
    <c:choose>
      <c:when test="${not empty currentUser and currentUser.admin}">
        <p>En tant qu'administrateur, vous disposez des menus <strong>Utilisateurs</strong> (liste des comptes) et <a href="${ctx}/admin/settings"><strong>Paramètres</strong></a>.
          Les comptes se créent sur le serveur avec <code>scripts/create-user.sh</code>.</p>
      </c:when>
      <c:otherwise>
        <p>Cette section concerne les administrateurs (menus « Utilisateurs » et « Paramètres »). Elle décrit ce qu'ils peuvent régler pour tous les utilisateurs.</p>
      </c:otherwise>
    </c:choose>
    <p>La page <strong>Paramètres</strong> permet de modifier, sans toucher au serveur :</p>
    <table>
      <thead><tr><th>Rubrique</th><th>Ce que l'on règle</th></tr></thead>
      <tbody>
        <tr><td>Logo et icône</td><td>Envoi d'un logo (en-tête, page de connexion) et de l'icône de l'onglet. PNG, JPEG, GIF, WebP ou ICO, 512 Ko maximum.</td></tr>
        <tr><td>Préréglages</td><td>Jeux de couleurs complets applicables en un clic : Bleu nuit, Graphite, Clair, Forêt.</td></tr>
        <tr><td>Identité</td><td>Nom de l'application, message d'accueil de la page de connexion, texte du pied de page, affichage des icônes d'aide.</td></tr>
        <tr><td>Apparence</td><td>Mode sombre ou clair, police, arrondi des coins.</td></tr>
        <tr><td>Couleurs</td><td>Chacune des 16 couleurs du site (fonds, textes, trois accents du dégradé, liens, états).</td></tr>
        <tr><td>Agenda et affichage</td><td>Vue par défaut de l'agenda, nombre de jours des « échéances proches », fuseau horaire.</td></tr>
        <tr><td>Limites</td><td>Nombre maximal de projets, de tâches et d'étapes.</td></tr>
        <tr><td>Sécurité</td><td>Tentatives avant blocage, durée du blocage, durée d'expiration de session (pour les prochaines connexions).</td></tr>
      </tbody>
    </table>
    <p class="muted">Tout est validé avant d'être enregistré : si une valeur est incorrecte, rien n'est modifié et le formulaire indique le problème.
      « Revenir aux valeurs par défaut » remet tous les réglages d'origine.</p>
  </section>

  <section class="card" id="faq">
    <h2>10. Questions fréquentes</h2>
    <dl class="faq">
      <dt>Pourquoi une tâche n'apparaît-elle pas dans l'agenda ?</dt>
      <dd>L'agenda n'affiche que les tâches qui ont une date de début ou une fin prévue (et les étapes qui ont une échéance), dans la période affichée. Vérifiez aussi le filtre de projet.</dd>
      <dt>Comment signaler qu'une tâche attend quelque chose ?</dt>
      <dd>Passez-la au statut « Bloquée » et précisez la raison dans la description.</dd>
      <dt>J'ai supprimé un projet par erreur, mes tâches sont-elles perdues ?</dt>
      <dd>Non : elles sont conservées, sans projet. Vous pouvez les rattacher à un autre projet depuis leur fiche.</dd>
      <dt>Les couleurs du site ne me conviennent pas.</dt>
      <dd>Demandez à un administrateur : les couleurs, la police et le nom se règlent dans « Paramètres ».</dd>
      <dt>Où voir ce qui a changé dans l'application ?</dt>
      <dd>Dans le <a href="${ctx}/changelog">journal des modifications</a> (lien aussi sur le numéro de version, en bas de chaque page).</dd>
    </dl>
  </section>
</main>
<%@ include file="/WEB-INF/jspf/footer.jspf" %>
