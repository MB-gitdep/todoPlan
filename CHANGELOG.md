# Journal des modifications

Format inspiré de [Keep a Changelog](https://keepachangelog.com/fr/1.1.0/).
Le versionnement suit [SemVer](https://semver.org/lang/fr/) : `MAJEUR.MINEUR.CORRECTIF`.

- **MAJEUR** : changement incompatible (ex. évolution du schéma SQL nécessitant une migration manuelle) ;
- **MINEUR** : nouvelle fonctionnalité compatible ;
- **CORRECTIF** : correction de bug ou de sécurité.

À chaque livraison : mettre à jour ce fichier, la version dans `pom.xml`, puis créer le tag git `vX.Y.Z`.

## [Non publié]

## [1.0.4] - 2026-11-02

### Corrigé
- `install.sh` : si le connecteur HTTP de `server.xml` avait déjà un attribut `address` (ajouté à la main),
  le script en ajoutait un second et Tomcat refusait de démarrer. Le connecteur est maintenant reconstruit
  proprement (un seul `address`), et la commande reste idempotente.

## [1.0.3] - 2026-11-02

### Modifié
- Port de Tomcat par défaut : **18080** (au lieu de 8081). Les configurations Apache et nginx pointent vers ce port.

## [1.0.2] - 2026-11-02

### Modifié
- Port de Tomcat par défaut : **8081** au lieu de 8080 (déjà utilisé par une autre application). Réglable avec `TOMCAT_PORT`.
- `install.sh` configure lui-même le connecteur Tomcat (port + écoute sur 127.0.0.1, sauvegarde de `server.xml`),
  refuse un port déjà occupé et empêche Tomcat de démarrer sur 8080 pendant l'installation.
- Configurations Apache et nginx, README : proxy vers le port 8081.

## [1.0.1] - 2026-10-29

### Ajouté
- `deploy/apache-webbase.conf` : configuration Apache (proxy inverse HTTPS) pour publier l'application
  sous `https://cv-mb.hd.free.fr/webbase/` derrière un Apache existant.

### Modifié
- README : procédure Apache ajoutée au chapitre « Production ».

## [1.0.0] - 2026-10-28

### Ajouté
- Application web Java (Servlet 6 / JSP / JSTL) pour Tomcat 10.1, packagée en WAR.
- Authentification par identifiant et mot de passe, avec rôles `USER` et `ADMIN`.
- Gestion de notes personnelles (liste, ajout, suppression) avec plafond de 200 notes par utilisateur.
- Page d'administration en lecture seule listant les comptes (`/admin/users`).
- Point de santé `GET /health` (UP/DOWN) pour la supervision.
- Persistance PostgreSQL via une ressource JNDI Tomcat (aucun secret dans le code ni dans le WAR).
- Scripts Debian : `install.sh` (installation complète idempotente), `deploy.sh` (mise à jour),
  `create-user.sh` (création / réinitialisation de compte).
- Exemple de configuration nginx (proxy HTTPS) et modèle de contexte Tomcat dans `deploy/`.
- Tests unitaires (hachage de mots de passe, limitation de tentatives, validation).
- Documentation : `README.md` et `docs/CAHIER_DES_CHARGES.md`.

### Sécurité
- Mots de passe hachés en PBKDF2-HMAC-SHA256 (210 000 itérations, sel aléatoire), comparaison en temps constant.
- Protection contre la force brute : 5 échecs maximum par couple (IP, identifiant) sur 15 minutes.
- Protection CSRF par jeton de session sur toutes les requêtes non sûres.
- Fixation de session évitée (nouvel identifiant à la connexion), cookie `HttpOnly` et `SameSite=Lax`,
  identifiant de session jamais transmis dans l'URL, expiration après 30 minutes d'inactivité.
- En-têtes HTTP de sécurité (CSP stricte sans script ni style inline, HSTS, `nosniff`, `frame-ancestors 'none'`...).
- Requêtes SQL exclusivement paramétrées ; contrôle de propriété sur chaque accès aux notes.
- Échappement systématique des sorties HTML (`<c:out>`), scriptlets Java interdits dans les JSP.
- Journalisation assainie contre l'injection de lignes de log.
- Compte SQL applicatif limité aux droits de lecture/écriture.

### Gestion des erreurs
- Hiérarchie d'exceptions (`AppException`, `ValidationException`, `DataAccessException`).
- Page d'erreur centrale : aucun détail technique affiché, numéro d'incident corrélé aux journaux.
