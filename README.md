# todoPlan

Application web Java de **gestion de projets et de tâches avec agenda**, prête à être installée sur
**Debian 12 ou 13** avec **Tomcat 10.1** et **PostgreSQL**. (Ancien nom : WebBase.)

| Élément | Choix |
|---|---|
| Langage / build | Java 17+ (JDK par défaut de Debian), Maven |
| Serveur | Tomcat 10.1 (paquet Debian `tomcat10`, Jakarta EE 10) |
| Web | Servlets 6, JSP + JSTL, CSS sans JavaScript |
| Base de données | PostgreSQL, accès JDBC via pool JNDI de Tomcat |
| Journalisation | `java.util.logging` (reprise par Tomcat → `journalctl`) |
| Tests | JUnit 5 (69 tests) |

Spécification : [`docs/CAHIER_DES_CHARGES.md`](docs/CAHIER_DES_CHARGES.md) · Historique : [`CHANGELOG.md`](CHANGELOG.md)

## Fonctionnalités

- **Projets** : statut, couleur, dates de début et de fin prévue, avancement (tâches terminées / tâches totales).
- **Tâches** : projet, statut (à faire, en cours, bloquée, terminée), priorité, début, fin prévue, fin réelle
  (posée automatiquement à la clôture), estimation en heures, retard calculé.
- **Étapes** : chaque tâche se découpe en étapes avec leur échéance ; l'avancement de la tâche en découle.
- **Agenda** : vues mois et semaine (début, étapes, fin prévue de chaque tâche), filtre par projet,
  navigation, liste de jours sur mobile, **export `.ics`** vers un autre agenda.
- **Tableau de bord** : compteurs, tâches en retard, échéances des 14 prochains jours, projets en cours.
- **Comptes** : connexion, rôles `USER` / `ADMIN`, liste des utilisateurs pour l'administrateur.
- **Aide intégrée** : icônes « ? » (infobulles) à côté des champs, **documentation d'utilisation** (menu Aide) et
  **journal des modifications** (lien sur le numéro de version) consultables dans l'application.
- **Paramètres** (administrateurs) : nom, logo, icône de l'onglet, couleurs, police, mode sombre/clair, vue d'agenda par
  défaut, fuseau horaire, limites, durée de session, seuils de blocage... tout se règle sans toucher au serveur.
- Chacun ne voit et ne modifie que ses propres projets et tâches.

## Installation rapide (Debian)

```bash
tar xzf todoplan-2.1.0.tar.gz && cd todoplan      # ou : git clone <url-du-depot> todoplan && cd todoplan
sudo ./scripts/install.sh                         # paquets, base, Tomcat, compilation, déploiement
sudo ./scripts/create-user.sh admin ADMIN         # premier compte administrateur
```

Tomcat écoute sur **127.0.0.1:18080** (le port 8080 reste libre pour une autre application). Pour un autre port :
`sudo TOMCAT_PORT=18081 ./scripts/install.sh` (le script refuse un port déjà occupé).
Test depuis le serveur : <http://127.0.0.1:18080/todoplan/health> ; en production, l'accès se fait par le proxy HTTPS
(voir plus bas). Le script est idempotent : on peut le relancer. Il génère lui-même le mot de passe de la base
(`/etc/todoplan/db.password`, lisible uniquement par root).

## Migration depuis WebBase

Si WebBase (version 1.x) est déjà installé sur le serveur, todoPlan s'installe **à côté** (autre base, autre adresse) :

```bash
sudo ./scripts/install.sh                          # installe todoPlan, WebBase reste en place
sudo ./scripts/migrate-from-webbase.sh             # copie les comptes et transforme les notes en tâches
# ... vérifier todoPlan : connexion, tâches ...
sudo ./scripts/migrate-from-webbase.sh --purge-old # supprime WebBase (confirmation « SUPPRIMER » demandée)
```

Les mots de passe sont repris tels quels (déjà hachés). Les anciennes notes deviennent des tâches « à faire » sans
projet. N'oubliez pas de remplacer le bloc `/webbase` d'Apache par celui de `deploy/apache-todoplan.conf`.

## Mise à jour

```bash
git pull
sudo ./scripts/deploy.sh      # compile, lance les tests, met le schéma SQL à jour, déploie, redémarre Tomcat
```

Si la compilation ou un test échoue, **rien n'est déployé**.

## Structure du projet

```
todoplan/
├── pom.xml                         build Maven (WAR)
├── CHANGELOG.md                    historique des versions
├── docs/CAHIER_DES_CHARGES.md      spécification du projet
├── db/schema.sql                   schéma PostgreSQL (rejouable)
├── deploy/
│   ├── todoplan-context.xml.template  ressource JNDI + RemoteIpValve pour Tomcat
│   ├── apache-todoplan.conf           proxy inverse Apache (https://cv-mb.hd.free.fr/todoplan/)
│   └── nginx-todoplan.conf            variante nginx
├── scripts/
│   ├── install.sh                  installation complète
│   ├── deploy.sh                   compilation + déploiement
│   ├── create-user.sh              création / réinitialisation d'un compte
│   ├── migrate-from-webbase.sh     reprise des données de WebBase
│   └── run-tests.sh                lancement des tests unitaires
└── src/
    ├── main/java/fr/exemple/todoplan/
    │   ├── servlet/    contrôleurs (tableau de bord, projets, tâches, agenda, aide, journal, paramètres, thème, login, admin, health, error)
    │   ├── filter/     en-têtes de sécurité, CSRF, authentification
    │   ├── security/   hachage, jetons CSRF, limitation de tentatives, sessions
    │   ├── dao/        accès SQL (requêtes paramétrées, filtrées par propriétaire)
    │   ├── service/    réglages en mémoire, thème CSS, grille d'agenda, export iCalendar, journal, images (testables seuls)
    │   ├── model/      objets métier immuables, énumérations (statuts, priorités, couleurs)
    │   ├── exception/  AppException, ValidationException, DataAccessException
    │   ├── util/       validation, journalisation sûre, dates
    │   ├── db/         accès au pool JNDI
    │   └── listener/   démarrage / arrêt
    ├── main/webapp/    JSP (WEB-INF/jsp), balises réutilisables (WEB-INF/tags : taskTable, projectForm, help), CSS, web.xml
    └── test/java/      tests unitaires
```

## Paramètres, apparence et aide (version 2.1)

### Page Paramètres (menu « Paramètres », administrateurs)

| Rubrique | Réglages |
|---|---|
| Logo et icône | envoi d'un **logo** (en-tête, page de connexion) et de l'**icône de l'onglet** : PNG, JPEG, GIF, WebP ou ICO, 512 Ko max. |
| Préréglages | Bleu nuit (défaut), Graphite, Clair, Forêt : un jeu complet de couleurs en un clic |
| Identité | nom de l'application, message d'accueil, texte du pied de page, icônes d'aide (afficher / masquer) |
| Apparence | mode sombre ou clair, police (4 choix), arrondi des coins |
| Couleurs | les 16 couleurs du site (fonds, textes, 3 accents du dégradé, liens, états) |
| Agenda et affichage | vue par défaut (mois / semaine), jours des « échéances proches », fuseau horaire |
| Limites | projets, tâches, étapes maximum |
| Sécurité | tentatives avant blocage, durée du blocage, expiration de session |

Tout est validé avant d'être enregistré (rien n'est modifié si une valeur est incorrecte), pris en compte immédiatement
et journalisé (qui a changé quoi). « Revenir aux valeurs par défaut » remet les réglages d'origine.
Les réglages sont stockés en base (`app_setting`), les images aussi (`app_asset`) : ils sont donc inclus dans les
sauvegardes `pg_dump`.

**S'accorder aux autres applications** : choisir un préréglage puis ajuster les couleurs, ou saisir directement les
couleurs des autres applications (sélecteur de couleur ou code `#rrggbb`). Le thème est servi comme une vraie feuille
de style (`/theme.css`, générée depuis les réglages) : la politique de sécurité du site, qui interdit les styles
« inline », reste intacte.

### Aide intégrée

- **Icônes « ? »** : infobulles au survol ou au clavier (Tab) sur les champs et les zones.
- **Documentation d'utilisation** : menu « Aide » (`/help`), avec sommaire, description de chaque fonction et FAQ ;
  les valeurs réglées (limites, session, blocage) y sont affichées telles qu'elles sont configurées.
- **Journal des modifications** : `/changelog`, lien sur le numéro de version en bas de page. Il lit le fichier
  `CHANGELOG.md`, embarqué dans le WAR à la compilation : il n'y a qu'un seul journal à tenir à jour. Un test
  automatique échoue si la version du `pom.xml` n'a pas d'entrée dans `CHANGELOG.md`.

## Compiler et tester à la main

```bash
sudo apt install default-jdk-headless maven
mvn clean package        # produit target/todoplan.war (tests inclus)
```

### Lancer les tests : `scripts/run-tests.sh`

```bash
./scripts/run-tests.sh                                  # tous les tests
./scripts/run-tests.sh ValidationTest                   # une classe
./scripts/run-tests.sh ValidationTest#titleIsTrimmed    # une seule méthode
./scripts/run-tests.sh --offline                        # sans Maven, sans téléchargement
```

Le script utilise Maven s'il est installé, sinon (ou avec `--offline`) il compile et lance les tests avec
`javac` et le JUnit de Debian : `sudo apt install default-jdk-headless junit5 libtomcat10-java`.
Il ne demande ni root ni base de données, et son code de sortie vaut 0 si tout passe, 1 sinon.

## Exploitation

| Besoin | Commande |
|---|---|
| Journaux en direct | `journalctl -u tomcat10 -f` (et `/var/log/tomcat10/`) |
| Redémarrer | `sudo systemctl restart tomcat10` |
| Santé | `curl -i http://127.0.0.1:18080/todoplan/health` |
| Sauvegarde de la base | `sudo -u postgres pg_dump todoplan \| gzip > todoplan-$(date +%F).sql.gz` |
| Restauration | `gunzip -c todoplan-AAAA-MM-JJ.sql.gz \| sudo -u postgres psql todoplan` |

Quand un utilisateur signale une erreur, il communique le **numéro d'incident** affiché (8 caractères) ;
la ligne `Incident xxxxxxxx` dans les journaux contient le détail technique.

## Production : HTTPS et durcissement

1. **HTTPS obligatoire** : placer un proxy inverse devant Tomcat. Tant que le trafic n'arrive pas en HTTPS,
   le cookie de session n'a pas le drapeau `Secure` et l'en-tête HSTS n'est pas envoyé.
   - **Apache** (`https://cv-mb.hd.free.fr/todoplan/`) : voir `deploy/apache-todoplan.conf`.
     ```bash
     sudo a2enmod proxy proxy_http headers
     # coller le contenu de deploy/apache-todoplan.conf dans le <VirtualHost *:443> existant, avant les règles WordPress
     sudo apache2ctl configtest && sudo systemctl reload apache2
     curl -i https://cv-mb.hd.free.fr/todoplan/health      # attendu : 200 {"status":"UP"}
     ```
   - **nginx** : `deploy/nginx-todoplan.conf` (certificat Let's Encrypt via `certbot`).
2. **Connecteur local uniquement** : fait automatiquement par `install.sh` (`address="127.0.0.1"` et port 18080 sur le
   connecteur HTTP de `/etc/tomcat10/server.xml`, sauvegarde dans `server.xml.orig-todoplan`). Seul le proxy peut joindre Tomcat.
   Si le port 8005 (arrêt de Tomcat) est aussi pris, modifier `<Server port="8005"` dans `server.xml`.
3. **Masquer la version de Tomcat** : dans `server.xml`, dans le `<Host>`, ajouter  
   `<Valve className="org.apache.catalina.valves.ErrorReportValve" showReport="false" showServerInfo="false"/>`.
4. **Pare-feu** : n'ouvrir que 80 et 443 (ex. `ufw allow 80,443/tcp`).
5. **Mises à jour** : activer `unattended-upgrades` pour recevoir les correctifs de sécurité de Debian.
6. Supprimer les applications d'exemple de Tomcat (`/var/lib/tomcat10/webapps/ROOT` par défaut) si inutiles.

## Sécurité : ce qui est en place

| Risque | Mesure |
|---|---|
| Mots de passe volés | PBKDF2-HMAC-SHA256, 210 000 itérations, sel unique |
| Force brute | 5 échecs / 15 min par (IP, identifiant), messages d'erreur identiques, temps de réponse égalisé |
| Injection SQL | `PreparedStatement` partout ; statuts, priorités, couleurs, tris : listes fermées |
| XSS | `<c:out>` partout, CSP sans script ni style inline, scriptlets interdits dans les JSP |
| CSRF | jeton par session sur tout POST, cookie `SameSite=Lax` |
| Vol / fixation de session | cookie `HttpOnly`, nouvel identifiant à la connexion, jamais dans l'URL |
| Accès aux données d'autrui (IDOR) | chaque requête filtre sur le propriétaire (étapes : via leur tâche) ; projet choisi vérifié |
| Clickjacking, sniffing | `frame-ancestors 'none'`, `X-Frame-Options`, `nosniff` |
| Fuite d'informations | pages d'erreur neutres, pas de pile d'appels, accès `/WEB-INF` impossible |
| Secrets | mot de passe SQL hors du code et du WAR (`/etc/tomcat10/Catalina/localhost/todoplan.xml`, 640) |
| Compte SQL compromis | droits limités à SELECT / INSERT / UPDATE / DELETE |
| Log injection, injection iCalendar | valeurs utilisateur assainies avant journalisation et avant export `.ics` |
| Abus de volume | plafonds par utilisateur (100 projets, 2000 tâches, 50 étapes par tâche par défaut, réglables) |
| Injection de CSS via les réglages | couleurs au format `#rrggbb` strict, polices en liste fermée, nombres bornés ; relus et re-validés à chaque chargement |
| Image piégée (logo, icône) | format vérifié sur le contenu du fichier (PNG, JPEG, GIF, WebP, ICO), SVG refusé, 512 Ko max, nom d'image limité à « logo » et « favicon » |
| Page de paramétrage | réservée au rôle ADMIN, jeton CSRF, tout ou rien, modifications journalisées |

**Limites connues** : le limiteur de tentatives est en mémoire (une seule instance Tomcat) ; un compte
désactivé en base reste connecté jusqu'à l'expiration de sa session ; pas d'authentification à deux facteurs ;
les projets et tâches sont personnels (pas de partage entre utilisateurs) ; l'export `.ics` est un téléchargement
manuel (pas d'abonnement automatique d'un agenda externe). Voir les évolutions dans le cahier des charges.

## Travailler avec git

- Branche `main` : toujours stable et déployable. Une branche par évolution (`feature/...`, `fix/...`).
- Messages de commit courts, à l'impératif, en français (ex. `Ajoute la recherche de tâches`).
- Pour chaque livraison : mettre à jour `CHANGELOG.md` et la `<version>` du `pom.xml` (un test vérifie qu'ils concordent), committer,
  puis `git tag -a v2.2.0 -m "Version 2.2.0"` et `git push --tags`.
- Ne jamais committer de secret : `.gitignore` exclut déjà les fichiers sensibles courants.

## Dépannage

| Symptôme | Piste |
|---|---|
| Tomcat ne démarre pas, `journalctl -u tomcat10` parle de `server.xml` | restaurer la sauvegarde `/etc/tomcat10/server.xml.orig-todoplan` puis relancer `install.sh` |
| Tomcat ne démarre pas (« Address already in use ») | un autre programme utilise le port : `sudo ss -ltnp \| grep :18080`, puis relancer `install.sh` avec `TOMCAT_PORT=...` |
| `/health` renvoie 503 | PostgreSQL arrêté ou mot de passe désynchronisé → relancer `sudo ./scripts/install.sh` |
| Erreur « Ressource JNDI introuvable » | `/etc/tomcat10/Catalina/localhost/todoplan.xml` absent → relancer `install.sh` |
| `ClassNotFoundException: org.postgresql.Driver` | lien du pilote manquant : `ls -l /usr/share/tomcat10/lib/postgresql.jar` |
| 503 d'Apache sur `/todoplan/` | Tomcat arrêté ou mauvais port dans `apache-todoplan.conf` : tester `curl -i http://127.0.0.1:18080/todoplan/health` |
| 403 après un long moment sur une page | session expirée : recharger la page |
| Le logo ou l'icône ne s'envoie pas (403 ou erreur) | fichier trop gros (512 Ko maximum) ou format non pris en charge (PNG, JPEG, GIF, WebP, ICO) |
| Les couleurs ne changent pas à l'écran | recharger la page en forçant le cache (Ctrl+F5) ; le thème est versionné, un simple rechargement suffit normalement |
