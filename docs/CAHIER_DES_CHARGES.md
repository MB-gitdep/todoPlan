# Cahier des charges — todoPlan

| | |
|---|---|
| **Projet** | todoPlan — gestion de projets, tâches et agenda (ex-WebBase) |
| **Version du document** | 2.3 (alignée sur la version 2.3.0 de l'application) |
| **Date** | 23 novembre 2026 |
| **Statut** | Livré (voir §13 pour les évolutions prévues) |

## 1. Contexte et objectifs

### 1.1 Contexte
WebBase fournissait un socle d'application web Java (connexion, notes, sécurité, déploiement Debian).
todoPlan en reprend toute l'ossature et la transforme en outil de **planification** : les notes deviennent des
tâches datées, regroupées en projets, découpées en étapes et visibles dans un agenda.

### 1.2 Objectifs
1. Planifier des projets : dates de début et de fin prévue, étapes, priorités, avancement, retards.
2. Retrouver toutes les échéances dans un **agenda** mensuel et hebdomadaire, exportable.
3. Garder la sécurité et la robustesse du socle (référentiel OWASP, gestion des erreurs, journalisation).
4. S'installer en quelques commandes sur Debian, derrière l'Apache existant (`https://exemple.org/todoplan/`).
5. Présenter une interface cohérente avec les autres applications de l'utilisateur : thème (couleurs, police, nom, logo, icône) entièrement modifiable depuis l'application.
6. Guider l'utilisateur : aide contextuelle (icônes « ? »), documentation d'utilisation et journal des modifications intégrés.

### 1.3 Hors périmètre (v2.0)
Partage de projets ou assignation de tâches entre utilisateurs, création de comptes depuis l'interface (reste un script serveur), commentaires, pièces jointes, notifications
(e-mail, push), diagramme de Gantt, dépendances entre tâches, tâches récurrentes, authentification à deux facteurs,
haute disponibilité, internationalisation, API REST.

## 2. Acteurs

| Acteur | Description | Droits |
|---|---|---|
| Visiteur | Non connecté | Page de connexion, `/health` |
| Utilisateur (`USER`) | Compte créé par script | Gérer **ses propres** projets, tâches, étapes ; consulter son agenda |
| Administrateur applicatif (`ADMIN`) | Idem + zone `/admin` | Lister les comptes ; modifier les paramètres de l'application (nom, logo, icône, couleurs, limites, sécurité...) |
| Exploitant système | Administrateur du serveur Debian | Installer, mettre à jour, sauvegarder, créer les comptes, migrer depuis WebBase |

## 3. Exigences fonctionnelles

### 3.1 Comptes et accès
| Id | Exigence | Priorité |
|---|---|---|
| F1 | Connexion par identifiant et mot de passe ; déconnexion détruisant la session | Obligatoire |
| F2 | Création / réinitialisation de comptes par script serveur (`create-user.sh`) | Obligatoire |
| F3 | L'administrateur consulte la liste des comptes (identifiant, rôle, état, création) | Obligatoire |
| F4 | `/health` indique si l'application et la base répondent (UP/DOWN, codes 200/503) | Obligatoire |

### 3.2 Projets
| Id | Exigence | Priorité |
|---|---|---|
| F10 | Créer un projet : nom (1–100), description (≤ 2000), statut, couleur, début et fin prévue facultatifs | Obligatoire |
| F11 | Statuts : actif, en pause, terminé, archivé ; couleurs : cyan, bleu, violet, rose, vert, orange | Obligatoire |
| F12 | Modifier un projet ; le supprimer (ses tâches sont **conservées**, sans projet) | Obligatoire |
| F13 | Liste des projets avec statut, dates, avancement (tâches terminées / totales), alerte d'échéance dépassée | Obligatoire |
| F14 | Fiche projet : récapitulatif, liste de ses tâches, ajout rapide d'une tâche | Obligatoire |

### 3.3 Tâches et étapes
| Id | Exigence | Priorité |
|---|---|---|
| F20 | Créer / modifier une tâche : titre (1–100), description (≤ 2000), projet (facultatif), statut, priorité, début, fin prévue, estimation en heures (0–10 000) | Obligatoire |
| F21 | Statuts : à faire, en cours, bloquée, terminée ; priorités : basse, normale, haute, urgente | Obligatoire |
| F22 | La date de fin réelle est posée automatiquement au passage à « terminée » et effacée si la tâche est rouverte | Obligatoire |
| F23 | Changement de statut rapide depuis la fiche | Souhaitable |
| F24 | Une tâche est « en retard » si sa fin prévue est dépassée et qu'elle n'est pas terminée ; le retard (jours) est affiché, y compris à la clôture | Obligatoire |
| F25 | Étapes d'une tâche : titre, échéance facultative, état fait / à faire, ajout, bascule, retrait | Obligatoire |
| F26 | Avancement d'une tâche = étapes faites / étapes totales (100 % si terminée ; sans étape, 0 % sinon) | Obligatoire |
| F27 | Liste des tâches avec recherche texte (titre, description), filtres (projet ou « sans projet », statut, priorité, en retard, masquer les terminées) et tri (fin prévue, priorité, récentes, titre) | Obligatoire |
| F28 | Supprimer une tâche (ses étapes sont supprimées avec elle) | Obligatoire |
| F29 | Plafonds : 100 projets, 2000 tâches par utilisateur, 50 étapes par tâche | Souhaitable |

### 3.4 Agenda et tableau de bord
| Id | Exigence | Priorité |
|---|---|---|
| F30 | Agenda en vue **mois** (grille du lundi au dimanche) et **semaine** ; navigation précédent / aujourd'hui / suivant | Obligatoire |
| F31 | Chaque jour affiche : débuts de tâches, échéances d'étapes, fins prévues de tâches ; chaque événement est un lien vers la tâche | Obligatoire |
| F32 | Les événements portent la couleur du projet ; terminés = barrés ; en retard = signalés | Obligatoire |
| F33 | Filtre de l'agenda par projet | Souhaitable |
| F34 | Sur mobile, l'agenda s'affiche comme une liste des jours ayant des événements | Souhaitable |
| F35 | Export iCalendar (`.ics`) de tous les événements de l'utilisateur (événements « journée entière ») | Souhaitable |
| F36 | Tableau de bord : compteurs par statut, nombre en retard, liste des tâches en retard, échéances des 14 prochains jours, projets en cours avec avancement | Obligatoire |

### 3.5 Aide, documentation et journal
| Id | Exigence | Priorité |
|---|---|---|
| F40 | Icônes d'aide « ? » (infobulles au survol et au clavier) sur les champs et zones principaux ; masquables globalement par l'administrateur | Obligatoire |
| F41 | Documentation d'utilisation intégrée (`/help`) : sommaire, description de chaque fonction, FAQ ; les valeurs réglées (limites, session, blocage) y reflètent la configuration réelle | Obligatoire |
| F42 | Journal des modifications intégré (`/changelog`) : versions, dates, rubriques ; version installée signalée ; source unique : le fichier `CHANGELOG.md` embarqué dans le WAR | Obligatoire |
| F43 | Le numéro de version en bas de page mène au journal ; la version du `pom.xml` doit avoir une entrée dans `CHANGELOG.md` (vérifié par test) | Souhaitable |

### 3.6 Paramétrage (administrateurs)
| Id | Exigence | Priorité |
|---|---|---|
| F50 | Page `/admin/settings` réservée au rôle ADMIN, générée depuis un catalogue de réglages (libellé, aide, type, bornes, valeur par défaut) | Obligatoire |
| F51 | Identité : nom de l'application (1–40), message d'accueil et pied de page (≤ 200), affichage des icônes d'aide | Obligatoire |
| F52 | Logo et icône de l'onglet envoyés depuis la page (PNG, JPEG, GIF, WebP, ICO ; 512 Ko max) ; retrait possible ; icône par défaut sinon | Obligatoire |
| F53 | Apparence : mode sombre/clair, police (4 choix), arrondi 0–24 px, **16 couleurs** modifiables, 4 préréglages applicables en un clic | Obligatoire |
| F54 | Affichage : vue par défaut de l'agenda, jours des échéances proches (1–60), fuseau horaire | Obligatoire |
| F55 | Limites : projets (1–1000), tâches (1–20 000), étapes par tâche (1–200) | Obligatoire |
| F56 | Sécurité : tentatives avant blocage (3–20), durée du blocage (1–1440 min), expiration de session (5–1440 min, pour les prochaines connexions) | Obligatoire |
| F57 | Validation complète avant enregistrement : si une valeur est invalide, **rien** n'est enregistré et la saisie est réaffichée avec le message | Obligatoire |
| F58 | Prise en compte immédiate pour tous les utilisateurs ; retour aux valeurs par défaut en un clic ; modifications journalisées (utilisateur et réglages touchés) | Obligatoire |
| F59 | Thème appliqué par une feuille de style générée (`/theme.css`) sans style « inline » ; page de connexion et pages d'erreur comprises | Obligatoire |

### 3.7 Règles de gestion
- Identifiants en minuscules, 3 à 50 caractères parmi `a-z 0-9 . _ -` ; mots de passe de 12 à 128 caractères.
- Un compte désactivé ne peut pas se connecter. Après 5 échecs pour un même couple (IP, identifiant) : blocage de 15 minutes.
- Session : expiration après 30 minutes d'inactivité.
- La fin prévue ne peut pas précéder le début (tâches et projets) ; dates comprises entre 2000 et 2100.
- Un utilisateur ne peut jamais lire ni modifier les données d'un autre ; un identifiant inexistant ou étranger donne la même réponse (404).
- « Aujourd'hui » est calculé dans le fuseau réglé (Europe/Paris par défaut), quel que soit le fuseau du serveur.
- Un réglage absent ou corrompu en base prend sa valeur par défaut : une panne ou une erreur de réglage ne peut pas rendre le site inutilisable.

### 3.8 Coffre-fort de secrets (facultatif)
| Id | Exigence | Priorité |
|---|---|---|
| F60 | Faire passer une installation existante au mode coffre-fort par un script (compte, copie du mot de passe, agent, service) | Souhaitable |
| F61 | Vérifier avant de conclure : fichier réécrit par l'agent, droits 640 groupe Tomcat, mot de passe identique, todoPlan répond sur `/health` | Obligatoire (si F60) |
| F62 | Retour arrière automatique si une vérification échoue (ancien fichier restauré, service supprimé, Tomcat redémarré) | Obligatoire (si F60) |
| F63 | Désactiver le mode : mot de passe relu du coffre, fichier de contexte réécrit sans agent, service supprimé | Souhaitable |
| F64 | `install.sh` respecte le mode : ni nouveau mot de passe, ni réécriture du fichier de contexte, ni modification du rôle SQL | Obligatoire (si F60) |
| F65 | Un seul modèle XML pour les deux modes | Souhaitable |
| F66 | Un mot de passe contenant `& < > "` reste valide dans le fichier de contexte (échappement XML) | Souhaitable |

## 4. Exigences de sécurité

| Id | Exigence | Mise en œuvre | OWASP |
|---|---|---|---|
| S1 | Contrôle d'accès « refus par défaut » | `AuthFilter` sur toutes les pages métier ; `/admin/*` réservé au rôle ADMIN | A01 |
| S2 | Cloisonnement des données | `owner_id` dans chaque requête ; étapes contrôlées via leur tâche ; projet d'une tâche vérifié | A01 |
| S3 | Mots de passe jamais en clair | PBKDF2-HMAC-SHA256, 210 000 itérations, sel aléatoire, comparaison en temps constant | A02 |
| S4 | Transport chiffré | HTTPS via Apache/nginx ; HSTS ; cookie `Secure` | A02 |
| S5 | Pas d'injection SQL | `PreparedStatement` ; SQL assemblé de fragments fixes ; énumérations et tris en listes fermées ; jokers LIKE échappés | A03 |
| S6 | Pas de XSS | `<c:out>` ; CSP sans script ni style inline ; scriptlets interdits dans les JSP | A03 |
| S7 | Protection CSRF | Jeton de session sur tout POST ; `SameSite=Lax` | A01 |
| S8 | Authentification robuste | Limiteur de tentatives ; message unique ; temps égalisé ; longueur max | A07 |
| S9 | Sessions sûres | `HttpOnly`, identifiant renouvelé à la connexion, cookie seul, expiration | A07 |
| S10 | Configuration durcie | En-têtes de sécurité ; pas de version affichée ; `/WEB-INF` inaccessible ; Tomcat limité à 127.0.0.1 | A05 |
| S11 | Secrets hors du code | Mot de passe SQL dans le contexte Tomcat (droits 640), jamais dans le WAR ni dans git | A05 |
| S12 | Moindre privilège | Compte SQL limité à SELECT/INSERT/UPDATE/DELETE ; build sans root | A05 |
| S13 | Journalisation sûre | Échecs de connexion, refus CSRF, suppressions, incidents ; valeurs assainies | A09 |
| S14 | Validation côté serveur | Classe `Validation` : bornes, dates ISO, entiers, énumérations, caractères de contrôle | A03 |
| S15 | Redirections non manipulables | Chemins fixes uniquement ; retour de liste par valeur fixe (`back=list`) | A01 |
| S16 | Export sûr | Échappement et repliement RFC 5545 ; un titre ne peut pas injecter de champs `.ics` | A03 |
| S17 | Anti-abus de volume | Plafonds par utilisateur et par tâche (réglables) ; limite de résultats des listes ; image ≤ 512 Ko | A04 |
| S18 | Pas d'injection de CSS par les réglages | Couleurs `#rrggbb` strict, polices en liste fermée, nombres bornés ; validation à l'enregistrement ET à la relecture | A03 |
| S19 | Téléversement d'images sûr | Format reconnu sur le **contenu** (magic bytes), SVG refusé, taille limitée, nom limité à « logo »/« favicon », jamais de chemin de fichier ; images stockées en base | A04 |
| S20 | Paramétrage protégé | Rôle ADMIN, jeton CSRF, tout-ou-rien, journalisation des modifications | A01 |
| S21 | Droits toujours à jour | Compte revérifié en base toutes les 60 s : compte désactivé ou supprimé déconnecté, rôle rétrogradé appliqué sans attendre la fin de session | A01 |
| S22 | Anti-force brute à plusieurs niveaux | Compteurs (IP + identifiant), (IP seule, 4× le seuil), (identifiant seul, 10× le seuil) ; seuils larges pour ne pas faciliter le verrouillage du compte d'autrui | A07 |
| S23 | Sessions anonymes bornées | Session d'avant connexion : 10 minutes | A05 |
| S24 | Aucun secret dans les commandes | Mots de passe et empreintes transmis par l'entrée standard ou des fichiers protégés, jamais en argument (visible avec `ps`) ; fichiers secrets créés en 600/640 dès la création | A02 |
| S25 | Aucun secret dans git | `.gitignore` (`.env`, clés, mots de passe, sauvegardes, contexte Tomcat généré) ; `scripts/check-secrets.sh` ; hook pre-commit ; contrôle de tout l'historique avant publication | A05 |
| S26 | Fichier `.env` sûr | Jamais exécuté, droits 600 exigés, propriétaire vérifié, clés connues et formats stricts, valeurs jamais affichées | A05 |
| S27 | Sauvegardes protégées | `scripts/backup.sh` : dossier 700, fichiers 600 ; sauvegardes exclues de git | A02
| S28 | Aucun secret en argument de commande en mode coffre-fort | Entrée standard et fichiers protégés ; vérifié par le test d'intégration (mot de passe, mot de passe spécial, mot de passe administrateur du coffre, secret_id) | A02 |
| S29 | Application limitée à son secret | Compte du coffre en lecture seule de `secret/todoplan`, utilisable depuis la machine locale seulement ; accès tracés dans le journal d'audit du coffre | A01 |
| S30 | Pas de copie résiduelle | Sauvegarde temporaire de l'ancien fichier effacée (`shred`) ; ancien fichier du mot de passe effaçable (`--delete-old-password`) | A05 |
| S31 | Agent durci | Service systemd : système de fichiers en lecture seule sauf le dossier du contexte, pas de fichier « core », pas de nouveaux privilèges | A05 | |

## 5. Gestion des exceptions

| Type | Origine | Traitement | Visible par l'utilisateur |
|---|---|---|---|
| `ValidationException` | Saisie invalide (titre vide, date incohérente, projet étranger...) | Rattrapée par la servlet : formulaire réaffiché avec la saisie (HTTP 400) | Oui : message clair |
| `DataAccessException` | Base inaccessible, SQL en échec | Encapsulée dans `ServletException`, traitée par `ErrorServlet` | Non : message neutre + n° d'incident |
| Paramètre structurel invalide | Identifiant ou action mal formés | 400 / 404 via `web.xml` | Non : page neutre |
| Autres exceptions / erreurs HTTP | Bug, 403, 404, 405... | `web.xml` redirige vers `ErrorServlet` | Non : message neutre (+ n° d'incident si 5xx) |

Règles : aucune pile d'appels affichée ; un seul point de journalisation des incidents ; le numéro d'incident
(8 caractères) apparaît à l'écran et dans la ligne de journal correspondante ; les ressources JDBC sont
toujours fermées (`try-with-resources`).

## 6. Exigences non fonctionnelles

| Id | Exigence |
|---|---|
| N1 | Environnement cible : Debian 12 ou 13, Tomcat 10.1, PostgreSQL du dépôt Debian, JDK ≥ 17 |
| N2 | Installation complète par `sudo ./scripts/install.sh`, idempotent ; port Tomcat réglable (`TOMCAT_PORT`, 18080 par défaut), écoute locale uniquement |
| N3 | Publication derrière l'Apache existant : `https://exemple.org/todoplan/` (`deploy/apache-todoplan.conf`) |
| N4 | Pages principales servies en moins de 500 ms pour 20 utilisateurs simultanés (hors hachage de mot de passe, volontairement coûteux) |
| N5 | Interface responsive (agenda en liste sur mobile), sans JavaScript, accessible au clavier, libellés associés aux champs |
| N6 | Thème centralisé dans `theme.css` (variables) : couleurs, police, arrondis modifiables sans toucher aux pages |
| N7 | Code commenté en français ; une classe = une responsabilité ; dépendances minimales (JSTL seul) |
| N8 | Tests unitaires obligatoires sur la logique sans base (sécurité, validation, agenda, export, calculs) ; le déploiement s'arrête si un test échoue |
| N9 | Sauvegarde et restauration documentées (`pg_dump`) ; migration depuis WebBase fournie |
| N10 | Encodage UTF-8 partout |
| N11 | Aide accessible : infobulles atteintes au clavier, texte lu par les lecteurs d'écran, libellés associés aux champs |
| N12 | La mise à jour (`deploy.sh`) applique aussi le schéma SQL (idempotent), sans perte de données |
| N13 | Logiciel libre sous licence MIT (fichier `LICENSE`, déclarée dans le `pom.xml`) |
| N14 | Sauvegarde automatisable (`backup.sh` + cron) avec rotation ; secrets hors du dépôt |
| N15 | Mode coffre-fort optionnel et réversible : l'application fonctionne à l'identique sans coffre |

## 7. Architecture

```
Navigateur ──HTTPS──▶ Apache ──HTTP local──▶ Tomcat 10.1 (127.0.0.1:18080) ── JNDI/JDBC ──▶ PostgreSQL
                                              └─ todoplan.war
                                                 Filtres : SecurityHeaders → Csrf → Auth
                                                 Servlets : Dashboard · Projects · Project · Tasks · Task · Agenda · Ics
                                                            Login · Logout · AdminUsers · Health · Error
                                                 DAO (Project, Task, Step, Agenda, User) → Database (pool JNDI)
                                                 Services : AgendaBuilder, IcsWriter
```

Chaîne de traitement : en-têtes de sécurité → contrôle CSRF → contrôle d'authentification → servlet → DAO → JSP.
Les JSP ne contiennent aucune logique (scriptlets interdits) ; les parties répétées sont des balises
réutilisables (`taskTable`, `projectForm`).

## 8. Modèle de données

| Table | Colonnes principales | Contraintes |
|---|---|---|
| `app_user` | id, username, password_hash, role, enabled, created_at | username unique et en minuscules ; role ∈ {USER, ADMIN} |
| `project` | id, owner_id, name, description, status, color, start_date, due_date, created_at | owner → `app_user` (cascade) ; statut et couleur : listes fermées ; fin ≥ début |
| `task` | id, owner_id, project_id, title, description, status, priority, start_date, due_date, completed_date, estimated_hours, created_at | owner → `app_user` (cascade) ; project → `project` (SET NULL) ; fin ≥ début ; heures 0–10 000 |
| `task_step` | id, task_id, title, due_date, done, position, created_at | task → `task` (cascade) |
| `app_setting` | setting_key, setting_value, updated_at | clé primaire = clé du réglage ; absent = valeur par défaut |
| `app_asset` | name, content_type, data (octets), updated_at | name ∈ {logo, favicon} |

Index : `task(owner_id, due_date)`, `task(project_id)`, `project(owner_id)`, `task_step(task_id)`.

## 9. Interface (pages)

| Page | URL | Contenu |
|---|---|---|
| Tableau de bord | `/dashboard` | Compteurs, retards, 14 prochains jours, projets en cours |
| Projets | `/projects` | Liste + création |
| Projet | `/project?id=` | Récapitulatif, tâches, modification, suppression |
| Tâches | `/tasks` | Filtres, tri, liste |
| Tâche | `/task?id=` ou `/task` | Récapitulatif, statut rapide, formulaire, étapes, suppression |
| Agenda | `/agenda?view=month\|week&date=&project=` | Grille, navigation, filtre, export |
| Export | `/agenda.ics` | Fichier iCalendar |
| Utilisateurs | `/admin/users` | Liste des comptes (ADMIN) |
| Paramètres | `/admin/settings` | Identité, logo, icône, préréglages, couleurs, affichage, limites, sécurité (ADMIN) |
| Aide | `/help` | Documentation d'utilisation |
| Journal | `/changelog` | Journal des modifications |
| Thème | `/theme.css` | Feuille de style générée (public) |
| Images | `/brand/logo`, `/brand/favicon` | Logo et icône (public) |

Charte visuelle par défaut : fond bleu nuit, dégradé cyan → indigo → rose pour les accents (repris du logo de
l'utilisateur), cartes sobres, badges de statut et de priorité, barres d'avancement. Toute la charte (couleurs,
police, arrondis, nom, logo, icône) se règle dans la page Paramètres pour s'accorder aux autres applications.

## 10. Déploiement et exploitation

- **Installation** : `scripts/install.sh` (paquets, base, compte SQL restreint, port et accès local de Tomcat, contexte, build, déploiement).
- **Mise à jour** : `git pull` puis `scripts/deploy.sh`.
- **Comptes** : `scripts/create-user.sh <identifiant> [USER|ADMIN]`.
- **Migration depuis WebBase** : `scripts/migrate-from-webbase.sh` (copie), puis `--purge-old` (suppression, sur confirmation).
- **Supervision** : `GET /health`, `journalctl -u tomcat10`.
- **Sauvegarde** : `pg_dump` quotidien recommandé, copie hors du serveur.
- **Évolution du schéma** : tout changement de `db/schema.sql` est décrit dans le CHANGELOG ; un changement incompatible incrémente la version majeure.

## 11. Qualité, tests et recette

### 11.1 Tests automatisés (JUnit 5, 71 tests)
Hachage, limiteur de tentatives, validation (bornes, dates, énumérations, identifiants, texte de recherche),
calcul d'avancement et de retard, construction des grilles d'agenda (début le lundi, jours hors mois, navigation,
tri des événements), export iCalendar (échappement, repliement, fin exclusive, injection), catalogue de réglages
(chaque valeur par défaut valide, bornes, formats, listes fermées, fuseaux), instantané des réglages (repli sur les valeurs
par défaut, version), préréglages (complets et valides), feuille de style générée (dont valeurs hostiles), reconnaissance
des images (SVG et HTML refusés), analyse du journal (dont garde-fou : le `pom.xml` et `CHANGELOG.md` doivent concorder). Lancés à chaque `mvn package` et à la demande par `scripts/run-tests.sh`.

### 11.2 Plan de recette manuelle

| N° | Scénario | Résultat attendu |
|---|---|---|
| R1 | Ouvrir `/todoplan/` sans être connecté | Redirection vers `/login` |
| R2 | Connexion correcte, puis mauvais mot de passe, puis identifiant inconnu | Accès au tableau de bord ; même message pour les deux échecs |
| R3 | 5 mauvais mots de passe consécutifs | 6ᵉ tentative refusée (« Trop de tentatives ») |
| R4 | Créer un projet avec une fin prévue antérieure au début | Refus avec message, saisie conservée |
| R5 | Créer un projet, y ajouter une tâche avec début, fin prévue et 3 étapes | Tâche visible dans le projet, avancement 0 % |
| R6 | Cocher 2 étapes sur 3 | Avancement 66 % (2 étapes sur 3, arrondi à l'entier inférieur) |
| R7 | Passer la tâche en « terminée » puis la rouvrir | Fin réelle posée, puis effacée ; avancement 100 % puis retour au calcul par étapes |
| R8 | Créer une tâche dont la fin prévue est hier | Marquée « en retard » (liste, fiche, tableau de bord) ; compteur du tableau de bord à jour |
| R9 | Agenda du mois : repérer début, étape et fin prévue de la tâche | Trois événements aux bonnes dates, couleur du projet |
| R10 | Changer de mois, de vue (semaine), filtrer par projet | Navigation et filtre corrects ; « Aujourd'hui » ramène à la date du jour |
| R11 | Agenda sur mobile (largeur < 760 px) | Liste des jours ayant des événements |
| R12 | Exporter `/agenda.ics` et l'importer dans un agenda | Événements « journée entière » aux bonnes dates |
| R13 | Saisir `<script>alert(1)</script>` dans un titre, une description, une étape | Texte affiché tel quel, aucun script exécuté |
| R14 | POST sans jeton CSRF (`curl`) | 403 |
| R15 | Deux utilisateurs : l'un ouvre `/task?id=` ou `/project?id=` de l'autre, tente de supprimer une étape de l'autre | 404 ; données intactes |
| R16 | Créer une tâche en choisissant (via requête forgée) le projet d'un autre utilisateur | « Projet introuvable » |
| R17 | Utilisateur `USER` ouvre `/admin/users` | 403 |
| R18 | Supprimer un projet contenant des tâches | Tâches conservées, « sans projet » |
| R19 | Arrêter PostgreSQL puis ouvrir `/tasks` | Page d'erreur neutre avec n° d'incident ; même n° dans les journaux |
| R20 | `curl -I` sur une page | En-têtes CSP, `nosniff`, `Cache-Control: no-store` |
| R21 | `/health` base arrêtée, puis démarrée | 503 puis 200 |
| R22 | Migration : `migrate-from-webbase.sh` sur une base WebBase contenant des notes | Comptes repris (même mot de passe), notes devenues tâches « à faire » |
| R23 | Inactif 30 minutes | Session expirée, retour à la connexion |
| R24 | Passer le curseur ou Tab sur une icône « ? » | Infobulle explicative affichée |
| R25 | Décocher « Icônes d'aide » dans les paramètres | Les icônes disparaissent partout ; l'aide complète reste dans le menu Aide |
| R26 | Menu Aide, puis clic sur le numéro de version | Documentation ; journal des modifications avec la version installée signalée |
| R27 | Utilisateur `USER` ouvre `/admin/settings` | 403 |
| R28 | Changer le nom, une couleur, appliquer le préréglage « Clair » | Effet immédiat sur toutes les pages, y compris la page de connexion |
| R29 | Saisir une couleur invalide (ou une valeur hors bornes) et enregistrer | Message précis, **aucun** réglage modifié, saisie conservée |
| R30 | Envoyer un logo PNG puis l'icône ; recharger | Logo en en-tête et à la connexion, icône dans l'onglet |
| R31 | Envoyer un fichier `.svg`, un fichier texte renommé `.png`, un fichier > 512 Ko | Refus avec message (ou 403 pour le fichier trop gros) ; image inchangée |
| R32 | Passer « Tentatives avant blocage » à 3, échouer 3 connexions | Blocage au 4ᵉ essai ; la documentation affiche 3 |
| R33 | Réduire la limite de tâches à une valeur inférieure au nombre existant, créer une tâche | « Limite de N tâches atteinte » |
| R34 | « Revenir aux valeurs par défaut » | Nom, couleurs et limites d'origine ; logo et icône conservés |
| R35 | Mise à jour depuis la 2.0.x avec `deploy.sh` | Tables `app_setting` et `app_asset` créées ; données conservées |
| R36 | Désactiver un compte en base (`UPDATE app_user SET enabled = false ...`) pendant qu'il est connecté, attendre 60 s, cliquer | Retour à la page de connexion |
| R37 | Rétrograder un administrateur connecté (`role = 'USER'`), attendre 60 s, ouvrir `/admin/settings` | 403 |
| R38 | 20 échecs depuis la même adresse avec 20 identifiants différents (seuil par défaut) | Connexion bloquée pour cette adresse (« Trop de tentatives ») |
| R39 | Pendant `install.sh`, dans un autre terminal : `ps aux \| grep -E 'psql\|sed'` | Aucun mot de passe dans la liste des processus |
| R40 | `ls -l /etc/todoplan/db.password /etc/tomcat10/Catalina/localhost/todoplan.xml` | `-rw-------` root ; `-rw-r-----` root:tomcat |
| R41 | Créer un `.env` en 644 puis lancer `install.sh` | Refus avec le message `chmod 600 .env`, sans afficher les valeurs |
| R42 | Ajouter un faux secret (ex. `password = "Secret12345"`) dans un fichier, `git add`, `git commit` | Commit bloqué par le hook, avec fichier et ligne indiqués | <!-- secret-scan: ignore -->
| R43 | `sudo ./scripts/backup.sh` puis `ls -l /var/backups/todoplan` | Dossier `drwx------`, fichier `-rw-------` |
| R44 | `vault-enable.sh` sur une installation de test | todoPlan répond ; `todoplan.xml` en `root:tomcat` 640 avec le commentaire « géré par l'agent » ; service `openbao-agent-todoplan` actif |
| R45 | Changer le mot de passe dans le coffre ET dans PostgreSQL | Fichier mis à jour en moins d'une minute, Tomcat redémarré, todoPlan répond |
| R46 | Redémarrer le serveur sans déverrouiller le coffre | Tomcat démarre avec le dernier fichier ; après déverrouillage, l'agent reprend |
| R47 | Relancer `install.sh` en mode coffre-fort | Mot de passe et fichier de contexte inchangés, todoPlan répond |
| R48 | `vault-disable.sh` | `db.password` recréé, contexte sans commentaire d'agent, service supprimé, todoPlan répond |
| R49 | `vault-enable.sh` avec le coffre scellé | Refus clair, aucune modification |
| R50 | Pendant `vault-enable.sh`, `ps aux` dans un autre terminal | Aucun mot de passe visible |
| R51 | `systemctl status openbao-agent-todoplan` et `journalctl -u openbao-agent-todoplan` | Service actif, aucune erreur |

## 12. Livrables

1. Code source versionné sous git (tag `v2.0.0`), commenté en français.
2. WAR généré par `mvn clean package`.
3. Scripts d'installation, de déploiement (schéma SQL compris), de gestion des comptes, de migration, de lancement des tests et de publication sur GitHub.
4. Schéma SQL, modèle de contexte Tomcat, configurations Apache et nginx.
5. `LICENSE` (MIT), `README.md` (langage courant), `docs/` (installation, sécurité, développement), `CHANGELOG.md` (aussi affiché dans l'application), ce cahier des charges, documentation d'utilisation intégrée (`/help`).
6. Tests unitaires.

## 13. Limites connues, évolutions et risques

### Limites de la v2.0
- Données personnelles : pas de partage ni d'assignation entre utilisateurs.
- Limiteur de tentatives en mémoire (une seule instance Tomcat, remis à zéro au redémarrage).
- Un compte désactivé ou rétrogradé conserve ses droits jusqu'à 60 secondes (délai de revérification).
- Pas de changement de mot de passe par l'utilisateur ni de récupération par e-mail.
- Export `.ics` manuel : pas d'abonnement automatique depuis un agenda externe.
- Les JSP et balises n'ont pas de tests automatisés d'exécution (elles sont seulement traduites et compilées par Jasper pendant le développement) : couvertes par la recette §11.2.
- Les réglages sont en mémoire et rechargés au plus toutes les 60 s : en cas de plusieurs instances Tomcat, un changement peut mettre jusqu'à une minute à se propager (une instance : immédiat).
- La durée de session modifiée ne s'applique qu'aux nouvelles connexions ; une image trop volumineuse est refusée par un 403 générique avant que la page ne puisse l'expliquer.

### Évolutions possibles

| Version | Évolution |
|---|---|
| 2.2 | Changement de mot de passe par l'utilisateur ; gestion des comptes depuis `/admin` (création, désactivation) ; glisser-déposer / modification rapide depuis l'agenda ; textes d'aide modifiables |
| 2.3 | Abonnement `.ics` par jeton secret révocable ; rappels par e-mail ; tâches récurrentes |
| 2.4 | Partage de projets et assignation de tâches ; diagramme de Gantt ; dépendances entre tâches |
| 3.0 | Authentification à deux facteurs (TOTP) ; migrations de schéma versionnées (Flyway) ; limiteur partagé en base |

### Risques

| Risque | Impact | Parade |
|---|---|---|
| Tomcat exposé directement en HTTP | Interception des sessions | Connecteur limité à 127.0.0.1 + proxy HTTPS |
| Perte de la base | Perte des données | Sauvegardes `pg_dump` régulières, testées |
| Faille dans une dépendance | Compromission | Dépendances minimales, mises à jour Debian automatiques |
| Thème différent de celui des autres applications | Incohérence visuelle | Palette tirée du logo ; alignement exact par la page Paramètres (couleurs, police, arrondi, logo) |
| Paramétrage erroné par un administrateur | Site illisible ou bloqué | Validation stricte, tout-ou-rien, bouton « valeurs par défaut », repli sur les défauts si une valeur est corrompue |
| Mot de passe administrateur faible | Accès aux comptes | Longueur minimale 12 imposée par le script |
