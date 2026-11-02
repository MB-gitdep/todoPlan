# WebBase

Application web Java **de base** (authentification, notes personnelles, administration),
prête à être installée sur **Debian 12 ou 13** avec **Tomcat 10.1** et **PostgreSQL**.
Elle sert de socle propre : sécurité, gestion des erreurs, journalisation, déploiement et
documentation sont déjà en place.

| Élément | Choix |
|---|---|
| Langage / build | Java 17+ (testé avec le JDK par défaut de Debian), Maven |
| Serveur | Tomcat 10.1 (paquet Debian `tomcat10`, Jakarta EE 10) |
| Web | Servlets 6, JSP + JSTL, CSS sans JavaScript |
| Base de données | PostgreSQL, accès JDBC via pool JNDI de Tomcat |
| Journalisation | `java.util.logging` (reprise par Tomcat → `journalctl`) |
| Tests | JUnit 5 |

La spécification complète est dans [`docs/CAHIER_DES_CHARGES.md`](docs/CAHIER_DES_CHARGES.md),
l'historique des versions dans [`CHANGELOG.md`](CHANGELOG.md).

## Installation rapide (Debian)

```bash
git clone <url-du-depot> webbase && cd webbase
sudo ./scripts/install.sh                      # paquets, base, Tomcat, compilation, déploiement
sudo ./scripts/create-user.sh admin ADMIN      # premier compte administrateur
```

Tomcat écoute sur **127.0.0.1:18080** (le port 8080 reste libre pour une autre application). Pour un autre port :
`sudo TOMCAT_PORT=18081 ./scripts/install.sh` (le script refuse un port déjà occupé).
Test depuis le serveur : <http://127.0.0.1:18080/webbase/health> ; en production, l'accès se fait par le proxy HTTPS (voir plus bas).

Le script d'installation est idempotent : on peut le relancer. Il génère lui-même le mot de passe
de la base (stocké dans `/etc/webbase/db.password`, lisible uniquement par root).

## Mise à jour

```bash
git pull
sudo ./scripts/deploy.sh      # compile, lance les tests, déploie, redémarre Tomcat
```

Si la compilation ou un test échoue, **rien n'est déployé**.

## Structure du projet

```
webbase/
├── pom.xml                         build Maven (WAR)
├── CHANGELOG.md                    historique des versions
├── docs/CAHIER_DES_CHARGES.md      spécification du projet
├── db/schema.sql                   schéma PostgreSQL (rejouable)
├── deploy/
│   ├── webbase-context.xml.template  ressource JNDI + RemoteIpValve pour Tomcat
│   └── nginx-webbase.conf            exemple de proxy HTTPS
├── scripts/
│   ├── install.sh                  installation complète
│   ├── deploy.sh                   compilation + déploiement
│   └── create-user.sh              création / réinitialisation d'un compte
└── src/
    ├── main/java/fr/exemple/webbase/
    │   ├── servlet/    contrôleurs (login, logout, notes, admin, health, error)
    │   ├── filter/     en-têtes de sécurité, CSRF, authentification
    │   ├── security/   hachage, jetons CSRF, limitation de tentatives, sessions
    │   ├── dao/        accès SQL (requêtes paramétrées)
    │   ├── db/         accès au pool JNDI
    │   ├── model/      objets métier immuables
    │   ├── exception/  AppException, ValidationException, DataAccessException
    │   ├── util/       validation, journalisation sûre, dates
    │   └── listener/   démarrage / arrêt
    ├── main/webapp/    JSP (WEB-INF/jsp), fragments, CSS, web.xml
    └── test/java/      tests unitaires
```

## Compiler et tester à la main

```bash
sudo apt install default-jdk-headless maven
mvn clean package        # produit target/webbase.war (tests inclus)
mvn test                 # tests seuls
```

## Exploitation

| Besoin | Commande |
|---|---|
| Journaux en direct | `journalctl -u tomcat10 -f` (et `/var/log/tomcat10/`) |
| Redémarrer | `sudo systemctl restart tomcat10` |
| Santé | `curl -i http://127.0.0.1:18080/webbase/health` |
| Sauvegarde de la base | `sudo -u postgres pg_dump webbase \| gzip > webbase-$(date +%F).sql.gz` |
| Restauration | `gunzip -c webbase-AAAA-MM-JJ.sql.gz \| sudo -u postgres psql webbase` |

Quand un utilisateur signale une erreur, il communique le **numéro d'incident** affiché
(8 caractères) ; la ligne `Incident xxxxxxxx` dans les journaux contient le détail technique.

## Production : HTTPS et durcissement

1. **HTTPS obligatoire** : placer un proxy inverse devant Tomcat. Tant que le trafic n'arrive pas en HTTPS,
   le cookie de session n'a pas le drapeau `Secure` et l'en-tête HSTS n'est pas envoyé.
   - **Apache** (cas de `https://cv-mb.hd.free.fr/webbase/`) : voir `deploy/apache-webbase.conf`.
     ```bash
     sudo a2enmod proxy proxy_http headers
     # coller le contenu de deploy/apache-webbase.conf dans le <VirtualHost *:443> existant, avant les règles WordPress
     sudo apache2ctl configtest && sudo systemctl reload apache2
     curl -i https://cv-mb.hd.free.fr/webbase/health      # attendu : 200 {"status":"UP"}
     ```
   - **nginx** : `deploy/nginx-webbase.conf` (certificat Let's Encrypt via `certbot`).
2. **Connecteur local uniquement** : fait automatiquement par `install.sh` (`address="127.0.0.1"` et port 18080 sur le
   connecteur HTTP de `/etc/tomcat10/server.xml`, sauvegarde dans `server.xml.orig-webbase`). Seul le proxy peut joindre Tomcat.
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
| Injection SQL | `PreparedStatement` partout |
| XSS | `<c:out>` partout, CSP sans script ni style inline, scriptlets interdits |
| CSRF | jeton par session sur tout POST, cookie `SameSite=Lax` |
| Vol / fixation de session | cookie `HttpOnly`, nouvel identifiant à la connexion, jamais dans l'URL |
| Accès aux données d'autrui (IDOR) | chaque requête filtre sur le propriétaire |
| Clickjacking, sniffing | `frame-ancestors 'none'`, `X-Frame-Options`, `nosniff` |
| Fuite d'informations | pages d'erreur neutres, pas de pile d'appels, accès `/WEB-INF` impossible |
| Secrets | mot de passe SQL hors du code et du WAR (`/etc/tomcat10/Catalina/localhost/webbase.xml`, 640) |
| Compte SQL compromis | droits limités à SELECT / INSERT / UPDATE / DELETE |
| Log injection | valeurs utilisateur assainies avant journalisation |

**Limites connues** : le limiteur de tentatives est en mémoire (une seule instance Tomcat) ; un compte
désactivé en base reste connecté jusqu'à l'expiration de sa session ; pas d'authentification à deux facteurs.
Ces points sont listés comme évolutions dans le cahier des charges.

## Travailler avec git

- Branche `main` : toujours stable et déployable. Une branche par évolution (`feature/...`, `fix/...`).
- Messages de commit courts, à l'impératif, en français (ex. `Ajoute la recherche de notes`).
- Pour chaque livraison : mettre à jour `CHANGELOG.md` et la `<version>` du `pom.xml`, committer,
  puis `git tag -a v1.1.0 -m "Version 1.1.0"` et `git push --tags`.
- Ne jamais committer de secret : `.gitignore` exclut déjà les fichiers sensibles courants.

## Dépannage

| Symptôme | Piste |
|---|---|
| Tomcat ne démarre pas, `journalctl -u tomcat10` parle de `server.xml` | restaurer la sauvegarde `/etc/tomcat10/server.xml.orig-webbase` puis relancer `install.sh` |
| Tomcat ne démarre pas (« Address already in use ») | un autre programme utilise le port : `sudo ss -ltnp \| grep :18080`, puis relancer `install.sh` avec `TOMCAT_PORT=...` |
| `/health` renvoie 503 | PostgreSQL arrêté ou mot de passe désynchronisé → relancer `sudo ./scripts/install.sh` |
| Erreur « Ressource JNDI introuvable » | `/etc/tomcat10/Catalina/localhost/webbase.xml` absent → relancer `install.sh` |
| `ClassNotFoundException: org.postgresql.Driver` | lien du pilote manquant : `ls -l /usr/share/tomcat10/lib/postgresql.jar` |
| 403 après un long moment sur une page | session expirée : recharger la page |
