# Cahier des charges — WebBase

| | |
|---|---|
| **Projet** | WebBase — socle d'application web Java sous Tomcat |
| **Version du document** | 1.0 (alignée sur la version 1.0.4 de l'application) |
| **Date** | 28 octobre 2026 |
| **Statut** | Livré (voir §12 pour les évolutions prévues) |

## 1. Contexte et objectifs

### 1.1 Contexte
Les nouvelles applications web internes repartent souvent de zéro sur les mêmes sujets
(connexion, sécurité, erreurs, déploiement). WebBase fournit un **socle minimal mais complet**,
déployable sur un serveur Debian standard, qui sert de point de départ à de futurs développements.

### 1.2 Objectifs
1. Disposer d'une application web Java fonctionnelle, installable en quelques commandes sur Debian.
2. Appliquer **par défaut** les bonnes pratiques de sécurité (référentiel OWASP).
3. Gérer proprement les erreurs : l'utilisateur ne voit jamais de détail technique, l'exploitant retrouve tout dans les journaux.
4. Fournir un code lisible, commenté en français, facile à faire évoluer.
5. Livrer avec la documentation, le suivi des versions (changelog, git) et les tests nécessaires à la maintenance.

### 1.3 Hors périmètre (v1.0)
Inscription libre des utilisateurs, récupération de mot de passe par e-mail, authentification à deux facteurs,
haute disponibilité (plusieurs instances), interface d'administration en écriture, internationalisation, API REST.

## 2. Acteurs

| Acteur | Description | Droits |
|---|---|---|
| Visiteur | Non connecté | Voir la page de connexion, consulter `/health` |
| Utilisateur (`USER`) | Compte créé par l'administrateur | Gérer **ses propres** notes |
| Administrateur applicatif (`ADMIN`) | Idem + zone `/admin` | Lister les comptes |
| Exploitant système | Administrateur du serveur Debian | Installer, mettre à jour, sauvegarder, créer les comptes (scripts) |

## 3. Exigences fonctionnelles

| Id | Exigence | Priorité |
|---|---|---|
| F1 | Un utilisateur se connecte avec un identifiant et un mot de passe | Obligatoire |
| F2 | Un utilisateur connecté peut se déconnecter ; la session est alors détruite | Obligatoire |
| F3 | Un utilisateur connecté peut créer une note (titre 1–100 caractères, contenu 0–2000) | Obligatoire |
| F4 | Un utilisateur connecté voit la liste de ses notes, de la plus récente à la plus ancienne | Obligatoire |
| F5 | Un utilisateur peut supprimer l'une de ses notes, jamais celle d'un autre | Obligatoire |
| F6 | Un utilisateur est limité à 200 notes | Souhaitable |
| F7 | Un administrateur consulte la liste des comptes (identifiant, rôle, état, date de création) | Obligatoire |
| F8 | Les comptes sont créés ou réinitialisés par script sur le serveur (`create-user.sh`) | Obligatoire |
| F9 | Un point `/health` indique si l'application et la base répondent (UP / DOWN) | Obligatoire |
| F10 | Les erreurs affichent une page claire ; les erreurs serveur donnent un numéro d'incident | Obligatoire |

### Règles de gestion
- Les identifiants sont en minuscules, 3 à 50 caractères parmi `a-z 0-9 . _ -`.
- Les mots de passe font 12 à 128 caractères.
- Un compte désactivé (`enabled = false`) ne peut pas se connecter.
- Après 5 échecs de connexion pour un même couple (IP, identifiant), les tentatives sont refusées pendant 15 minutes.
- Une session expire après 30 minutes d'inactivité.

## 4. Exigences de sécurité

Mesure rattachée aux catégories de l'OWASP Top 10 (2021).

| Id | Exigence | Mise en œuvre | OWASP |
|---|---|---|---|
| S1 | Contrôle d'accès « refus par défaut » | `AuthFilter` ; zone `/admin/*` réservée au rôle ADMIN | A01 |
| S2 | Un utilisateur n'accède qu'à ses données | Filtre `owner_id` dans chaque requête de `NoteDao` | A01 |
| S3 | Mots de passe jamais stockés en clair | PBKDF2-HMAC-SHA256, 210 000 itérations, sel aléatoire | A02 |
| S4 | Transport chiffré | HTTPS via proxy inverse (Apache ou nginx) ; HSTS ; cookie `Secure` | A02 |
| S5 | Pas d'injection SQL | `PreparedStatement` exclusivement | A03 |
| S6 | Pas de XSS | `<c:out>` ; CSP sans inline ; scriptlets interdits | A03 |
| S7 | Protection CSRF | Jeton de session sur tout POST ; `SameSite=Lax` | A01 |
| S8 | Authentification robuste | Limiteur de tentatives ; message unique ; temps égalisé ; longueur max | A07 |
| S9 | Sessions sûres | `HttpOnly`, renouvellement de l'identifiant à la connexion, cookie seul, expiration | A07 |
| S10 | Configuration durcie | En-têtes de sécurité ; pas de version affichée ; `/WEB-INF` inaccessible | A05 |
| S11 | Secrets hors du code | Mot de passe SQL dans le contexte Tomcat (droits 640), jamais dans le WAR ni dans git | A05 |
| S12 | Moindre privilège | Compte SQL limité à SELECT/INSERT/UPDATE/DELETE ; build sans root | A05 |
| S13 | Journalisation utile et sûre | Échecs de connexion, refus CSRF, incidents ; valeurs assainies | A09 |
| S14 | Validation des entrées côté serveur | Classe `Validation` ; bornes de longueur ; caractères de contrôle refusés | A03 |
| S15 | Redirections non manipulables | Redirections vers des chemins fixes uniquement | A01 |
| S16 | Composants à jour | Dépendances minimales (JSTL seul) ; paquets Debian mis à jour (`unattended-upgrades`) | A06 |

## 5. Gestion des exceptions

| Type | Origine | Traitement | Visible par l'utilisateur |
|---|---|---|---|
| `ValidationException` | Saisie invalide | Rattrapée par la servlet, page réaffichée (HTTP 400) | Oui : message clair |
| `DataAccessException` | Base inaccessible, SQL en échec | Encapsulée dans `ServletException`, traitée par `ErrorServlet` | Non : message neutre + n° d'incident |
| Autres exceptions / erreurs HTTP | Bug, 403, 404, 405... | `web.xml` redirige vers `ErrorServlet` | Non : message neutre (+ n° d'incident si 5xx) |

Règles : aucune pile d'appels affichée ; un seul point de journalisation des incidents ;
le numéro d'incident (8 caractères) apparaît à l'écran et dans la ligne de journal correspondante ;
les ressources JDBC sont toujours fermées (`try-with-resources`).

## 6. Exigences non fonctionnelles

| Id | Exigence |
|---|---|
| N1 | Environnement cible : Debian 12 ou 13, Tomcat 10.1, PostgreSQL du dépôt Debian, JDK ≥ 17 |
| N2 | Installation complète par `sudo ./scripts/install.sh`, idempotent ; port Tomcat réglable (`TOMCAT_PORT`, 18080 par défaut), écoute locale uniquement |
| N3 | Page de connexion et liste de notes servies en moins de 500 ms pour 20 utilisateurs simultanés (hors hachage, volontairement coûteux) |
| N4 | Interface lisible sur mobile (responsive), mode sombre automatique, sans JavaScript |
| N5 | Code commenté en français ; une classe = une responsabilité ; pas de dépendance superflue |
| N6 | Tests unitaires obligatoires pour la sécurité (hachage, limitation) et la validation ; le déploiement s'arrête si un test échoue |
| N7 | Sauvegarde et restauration documentées (`pg_dump`) |
| N8 | Encodage UTF-8 partout |

## 7. Architecture

```
Navigateur ──HTTPS──▶ Apache/nginx ──HTTP local──▶ Tomcat 10.1 ── JNDI/JDBC ──▶ PostgreSQL
                                             └─ webbase.war
                                                Filtres : SecurityHeaders → Csrf → Auth
                                                Servlets : Login · Logout · Notes · AdminUsers · Health · Error
                                                DAO → Database (pool JNDI)
```

Chaîne de traitement d'une requête : en-têtes de sécurité → contrôle CSRF → contrôle d'authentification
(URL protégées) → servlet → DAO → JSP. Les JSP ne contiennent aucune logique (scriptlets interdits).

## 8. Modèle de données

| Table `app_user` | Type | Contraintes |
|---|---|---|
| id | BIGSERIAL | clé primaire |
| username | VARCHAR(50) | unique, non nul, en minuscules |
| password_hash | VARCHAR(255) | non nul (format `pbkdf2_sha256$it$sel$hash`) |
| role | VARCHAR(10) | `USER` ou `ADMIN` |
| enabled | BOOLEAN | défaut vrai |
| created_at | TIMESTAMPTZ | défaut `now()` |

| Table `note` | Type | Contraintes |
|---|---|---|
| id | BIGSERIAL | clé primaire |
| owner_id | BIGINT | clé étrangère → `app_user(id)`, suppression en cascade, indexée |
| title | VARCHAR(100) | non nul |
| content | VARCHAR(2000) | non nul, défaut vide |
| created_at | TIMESTAMPTZ | défaut `now()` |

## 9. Déploiement et exploitation

- **Installation** : `scripts/install.sh` (paquets, base, compte SQL restreint, contexte Tomcat, build, déploiement).
- **Mise à jour** : `git pull` puis `scripts/deploy.sh`.
- **Comptes** : `scripts/create-user.sh <identifiant> [USER|ADMIN]`.
- **Supervision** : `GET /health` (200 / 503), `journalctl -u tomcat10`.
- **Sauvegarde** : `pg_dump` quotidien recommandé, copie hors du serveur.
- **Évolution du schéma** : tout changement de `db/schema.sql` est décrit dans le CHANGELOG ; un changement incompatible incrémente la version majeure.

## 10. Qualité, tests et recette

### 10.1 Tests automatisés (JUnit 5)
Hachage (bon/mauvais mot de passe, sel unique, empreintes malformées), limiteur de tentatives (seuil, fenêtre, remise à zéro),
validation des saisies (bornes, caractères de contrôle, valeurs nulles). Lancés à chaque `mvn package`.

### 10.2 Plan de recette manuelle

| N° | Scénario | Résultat attendu |
|---|---|---|
| R1 | Ouvrir `/webbase/` sans être connecté | Redirection vers `/login` |
| R2 | Se connecter avec un bon mot de passe | Accès à `/notes` |
| R3 | Se connecter avec un mauvais mot de passe, puis avec un identifiant inconnu | Même message d'erreur dans les deux cas |
| R4 | 5 mauvais mots de passe consécutifs | 6ᵉ tentative refusée (« Trop de tentatives ») |
| R5 | Créer une note de 101 caractères de titre | Refus avec message, saisie conservée |
| R6 | Créer, afficher, supprimer une note | Comportement conforme à F3–F5 |
| R7 | Saisir `<script>alert(1)</script>` dans un titre | Texte affiché tel quel, aucun script exécuté |
| R8 | Envoyer un POST sans jeton CSRF (`curl`) | 403 |
| R9 | Deux utilisateurs : l'un tente de supprimer la note de l'autre (id modifié) | « Note introuvable », note intacte |
| R10 | Utilisateur `USER` ouvre `/admin/users` | 403 |
| R11 | Administrateur ouvre `/admin/users` | Liste des comptes, sans empreintes |
| R12 | Arrêter PostgreSQL puis ouvrir `/notes` | Page d'erreur neutre avec n° d'incident ; même n° dans les journaux |
| R13 | Ouvrir `/webbase/inexistant` et `/webbase/error` | Page 404 neutre |
| R14 | `curl -I` sur une page | En-têtes CSP, `nosniff`, `Cache-Control: no-store` présents |
| R15 | `/health` base arrêtée, puis base démarrée | 503 puis 200 |
| R16 | Rester inactif 30 minutes | Session expirée, retour à la connexion |

## 11. Livrables

1. Code source versionné sous git (tag `v1.0.0`), commenté en français.
2. WAR généré par `mvn clean package`.
3. Scripts d'installation, de déploiement et de gestion des comptes.
4. Schéma SQL, modèle de contexte Tomcat, exemple de configuration nginx.
5. `README.md` (installation, exploitation, durcissement), `CHANGELOG.md`, ce cahier des charges.
6. Tests unitaires.

## 12. Évolutions envisagées, limites et risques

### Limites connues de la v1.0
- Limiteur de tentatives en mémoire (une seule instance Tomcat, remis à zéro au redémarrage).
- Un compte désactivé reste connecté jusqu'à l'expiration de sa session.
- Pas de changement de mot de passe par l'utilisateur ni de récupération par e-mail.

### Évolutions possibles

| Version | Évolution |
|---|---|
| 1.1 | Changement de mot de passe par l'utilisateur ; désactivation / activation de comptes depuis `/admin` |
| 1.2 | Vérification de l'état du compte à chaque requête ; journal d'audit des actions d'administration |
| 2.0 | Authentification à deux facteurs (TOTP) ; migrations de schéma versionnées (Flyway) ; limiteur partagé en base |

### Risques

| Risque | Impact | Parade |
|---|---|---|
| Tomcat exposé directement en HTTP | Interception des sessions | Connecteur limité à 127.0.0.1 + proxy HTTPS (README) |
| Perte de la base | Perte des données | Sauvegardes `pg_dump` régulières, testées |
| Faille dans une dépendance | Compromission | Dépendances minimales, mises à jour Debian automatiques |
| Mot de passe administrateur faible | Accès aux comptes | Longueur minimale 12 imposée par le script |
