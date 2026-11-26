# Journal des modifications

Format inspiré de [Keep a Changelog](https://keepachangelog.com/fr/1.1.0/).
Le versionnement suit [SemVer](https://semver.org/lang/fr/) : `MAJEUR.MINEUR.CORRECTIF`.

- **MAJEUR** : changement incompatible (ex. évolution du schéma SQL nécessitant une migration manuelle) ;
- **MINEUR** : nouvelle fonctionnalité compatible ;
- **CORRECTIF** : correction de bug ou de sécurité.

À chaque livraison : mettre à jour ce fichier, la version dans `pom.xml`, puis créer le tag git `vX.Y.Z`.

## [Non publié]

## [2.3.0] - 2026-11-23

### Ajouté
- **Mode coffre-fort (facultatif)** : le mot de passe de la base de données peut être géré par le coffre OpenBao du projet
  `openbao-debian`. `scripts/vault-enable.sh` fait passer une installation existante à ce mode : compte de l'application,
  copie du mot de passe dans le coffre, agent OpenBao et son service systemd, puis **vérifications** (fichier réécrit,
  droits 640 groupe Tomcat, même mot de passe, todoPlan répond sur `/health`). Si une vérification échoue, le script
  **revient en arrière tout seul** (ancien fichier remis, Tomcat redémarré). `scripts/vault-disable.sh` revient au mode normal.
- `install.sh` respecte ce mode : il ne régénère pas le mot de passe, ne réécrit pas le fichier de contexte et ne touche
  pas au rôle PostgreSQL.
- Un seul modèle XML (`deploy/todoplan-context.xml.template`) sert aux deux modes ; l'agent en dérive son modèle.
- Un mot de passe contenant `& < > "` reste valide dans le fichier de contexte (échappement XML).
- `tests/vault-integration.sh` : test d'intégration avec un vrai serveur OpenBao temporaire (61 contrôles).

### Sécurité
- En mode coffre-fort, le mot de passe n'apparaît dans aucun argument de commande (vérifié par le test d'intégration),
  l'accès est tracé dans le journal d'audit du coffre, et le compte de l'application est en lecture seule sur son seul secret.
- La sauvegarde temporaire de l'ancien fichier de contexte est effacée (`shred`) à la fin ; l'ancien fichier du mot de passe
  peut l'être aussi (`--delete-old-password`).

## [2.2.0] - 2026-11-14

### Ajouté
- **Licence MIT** (fichier `LICENSE`).
- **Contrôle des secrets** : `scripts/check-secrets.sh` (fichiers interdits, clés privées, jetons GitHub/AWS/Slack, mots de passe
  en clair, identifiants dans une adresse ; ne montre jamais la valeur trouvée) et hook `.githooks/pre-commit` qui bloque un commit
  contenant un secret. `scripts/github-setup.sh` active le hook et examine tout l'historique avant le premier envoi.
- **Fichier `.env`** (modèle : `.env.example`) pour les réglages facultatifs de l'installation, chargé par `scripts/lib-env.sh` :
  jamais exécuté, droits 600 exigés, clés et formats stricts. Il est exclu de git.
- `scripts/backup.sh` : sauvegarde de la base lisible par root seulement, rotation des plus anciennes.

### Sécurité
- **Plus aucun secret en argument de commande** : `install.sh` et `create-user.sh` n'exposent plus le mot de passe de la base ni
  l'empreinte d'un mot de passe dans la liste des processus (`ps`) ; fichiers secrets créés avec les bons droits dès leur création.
- **Droits à jour** : un compte désactivé est déconnecté, et un administrateur rétrogradé perd ses droits, au plus 60 secondes
  après le changement (avant : à l'expiration de la session).
- **Blocage des connexions à trois niveaux** : adresse + identifiant, toute l'adresse (4 fois le seuil), tout l'identifiant
  (10 fois le seuil) : changer d'identifiant à chaque série d'essais ne permet plus de contourner la limite.
- Session non connectée limitée à 10 minutes (empêche d'en accumuler en mémoire) ; en-tête `Cross-Origin-Resource-Policy`.

### Modifié
- `.gitignore` renforcé : `.env`, clés et certificats privés, mots de passe, fichier de contexte Tomcat généré, sauvegardes.
- Documentation : sauvegardes via `backup.sh` (la commande `pg_dump > fichier` donnait un fichier lisible par tous), emplacement des
  secrets, protection contre les fuites sur GitHub.
- Le commentaire du modèle de contexte Tomcat n'est plus rempli avec le mot de passe lors de l'installation.

## [2.1.1] - 2026-11-13

### Ajouté
- `scripts/github-setup.sh` : relie le dossier à un dépôt GitHub et envoie le code et toutes les versions ;
  option pour remplacer l'identité provisoire des anciens commits.
- `.gitattributes` : fins de ligne homogènes (indispensable pour les scripts shell).
- Documents `docs/INSTALLATION.md`, `docs/SECURITE.md` et `docs/DEVELOPPEMENT.md`.

### Modifié
- README simplifié et réécrit en langage courant : à quoi ça sert, installation en 4 étapes, utilisation, mise à jour,
  sauvegarde. Le détail technique est déplacé dans `docs/`.
- Le nom de domaine d'exemple (`exemple.org`) remplace le domaine personnel dans la documentation et la configuration Apache.

## [2.1.0] - 2026-11-10

### Ajouté
- **Page Paramètres** (administrateurs) : nom de l'application, logo, icône de l'onglet, message d'accueil, pied de page,
  mode sombre/clair, police, arrondi, les 16 couleurs du site, préréglages de couleurs (Bleu nuit, Graphite, Clair, Forêt),
  vue d'agenda par défaut, échéances proches, fuseau horaire, limites (projets, tâches, étapes) et sécurité
  (tentatives avant blocage, durée du blocage, expiration de session). Tout est validé avant enregistrement.
- **Documentation d'utilisation** intégrée à l'application (menu Aide).
- **Journal des modifications** intégré à l'application (lien sur le numéro de version) : il lit ce fichier CHANGELOG.md.
- **Icônes d'aide « ? »** à côté des champs et des zones (infobulles au survol et au clavier), masquables dans les paramètres.
- Tables `app_setting` et `app_asset` ; `deploy.sh` met désormais le schéma de la base à jour à chaque déploiement.

### Modifié
- Le thème visuel est généré depuis les réglages (`/theme.css`) : le fichier statique `theme.css` est supprimé.
- Les limites, la durée de session, les seuils de blocage, la vue d'agenda par défaut et le fuseau horaire ne sont plus codés
  en dur : ils viennent des réglages (valeurs par défaut inchangées).

### Sécurité
- Couleurs en `#rrggbb` strict, polices en liste fermée : aucune injection de CSS possible depuis les réglages.
- Logo et icône : format vérifié sur le contenu du fichier (PNG, JPEG, GIF, WebP, ICO ; SVG refusé), 512 Ko maximum.
- Page de paramétrage réservée au rôle ADMIN, protégée par jeton CSRF ; rien n'est enregistré si une valeur est invalide ;
  modifications journalisées (utilisateur et réglages touchés).

## [2.0.1] - 2026-11-03

### Ajouté
- `scripts/run-tests.sh` : lance les tests unitaires (tous, une classe ou une méthode), avec Maven ou, hors ligne,
  avec `javac` et le JUnit de Debian ; code de sortie exploitable dans un script.

## [2.0.0] - 2026-11-03

> Version majeure : l'application WebBase devient **todoPlan** (nouveau nom, nouvelle base `todoplan`,
> nouvelle adresse `/todoplan`). Migration des données : `scripts/migrate-from-webbase.sh`.

### Ajouté
- **Projets** : nom, description, statut (actif, en pause, terminé, archivé), couleur, dates de début et de fin prévue,
  avancement calculé.
- **Tâches** (remplacent les notes) : projet, statut (à faire, en cours, bloquée, terminée), priorité, date de début,
  date de fin prévue, date de fin réelle (automatique), estimation en heures, détection du retard.
- **Étapes** d'une tâche, avec échéance prévue et suivi de l'avancement.
- **Agenda** mensuel et hebdomadaire : débuts, fins prévues et échéances d'étapes, filtre par projet,
  affichage en liste sur mobile, export iCalendar (`/agenda.ics`).
- **Tableau de bord** : compteurs par statut, tâches en retard, échéances des 14 prochains jours, projets en cours.
- Liste des tâches avec recherche, filtres (projet, statut, priorité, retard) et tri.
- Thème visuel : fond bleu nuit et dégradé cyan/violet/rose, centralisé dans `static/css/theme.css`.
- Script `migrate-from-webbase.sh` (comptes et notes de WebBase repris en comptes et tâches).
- Tests unitaires supplémentaires : validation des dates et des énumérations, grille d'agenda, export iCalendar,
  calcul d'avancement et de retard (38 tests).

### Modifié
- Renommage : paquet Java `fr.exemple.todoplan`, WAR `todoplan.war`, contexte `/todoplan`, base et rôle SQL
  `todoplan`, ressource JNDI `jdbc/todoplan`, secrets dans `/etc/todoplan`.
- Configurations Apache et nginx : chemin `/todoplan/`.
- `install.sh` : gère l'ancienne sauvegarde `server.xml.orig-webbase` lors du passage de WebBase à todoPlan.

### Sécurité
- Même socle que 1.x ; en plus : listes fermées pour statuts, priorités, couleurs et tris (aucune valeur du
  client dans le SQL), vérification que le projet choisi appartient à l'utilisateur, contrôle de propriété sur
  les étapes via leur tâche, échappement des jokers de recherche, export iCalendar protégé contre l'injection
  de champs, plafonds (100 projets, 2000 tâches, 50 étapes par tâche).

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
  sous `https://exemple.org/webbase/` derrière un Apache existant.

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
