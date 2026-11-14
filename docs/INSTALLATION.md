# Installation et exploitation

Ce document complète le [README](../README.md) : ouvrir l'application sur internet, restaurer une sauvegarde, résoudre un problème.

## Ce que fait `scripts/install.sh`

1. Installe Java, Tomcat 10, PostgreSQL, Maven et le pilote de base de données.
2. Génère un mot de passe pour la base de données et le range dans `/etc/todoplan/db.password` (lisible par l'administrateur seulement).
3. Crée la base `todoplan` et un compte de base de données qui n'a que les droits de lecture et d'écriture (il ne peut pas supprimer de table).
4. Configure Tomcat : port 18080, accessible uniquement depuis le serveur. Une copie de l'ancien `server.xml` est gardée dans `server.xml.orig-todoplan`.
5. Compile l'application, lance les tests et la déploie.

### Réglages facultatifs et secrets : le fichier `.env`

Au lieu de passer des options sur la ligne de commande, on peut les écrire dans un fichier `.env` à la racine du projet :

```bash
cp .env.example .env
chmod 600 .env          # obligatoire : le script refuse un .env lisible par d'autres utilisateurs
nano .env
```

| Réglage | Rôle |
|---|---|
| `TOMCAT_PORT` | Port local de Tomcat (défaut 18080) |
| `DB_PASSWORD` | Mot de passe de la base, 16 à 64 lettres et chiffres. Laissez vide pour qu'il soit généré (recommandé) |

Le fichier `.env` est **exclu de git** (`.gitignore`) : il ne part jamais sur GitHub. Il n'est jamais exécuté : seules ces deux clés
sont lues, avec un format strict, et les valeurs ne s'affichent jamais dans un message d'erreur.
Une variable déjà définie sur la ligne de commande est prioritaire sur le `.env`.

### Où sont rangés les secrets ?

| Secret | Emplacement | Droits |
|---|---|---|
| Mot de passe de la base | `/etc/todoplan/db.password` | lisible par root seulement (600) |
| Même mot de passe, pour Tomcat | `/etc/tomcat10/Catalina/localhost/todoplan.xml` | root et Tomcat seulement (640) |
| Réglages facultatifs | `.env` dans le dossier du projet | lisible par son propriétaire seulement (600), ignoré par git |
| Mots de passe des utilisateurs | base de données, sous forme chiffrée | jamais en clair |
| Sauvegardes | `/var/backups/todoplan` | root seulement (700 / 600) |

Aucun de ces fichiers n'est dans le dépôt. Les scripts n'écrivent jamais un secret dans une commande (ce que n'importe quel utilisateur
du serveur pourrait lire avec `ps`) : tout passe par l'entrée standard ou des fichiers protégés.

### Changer le port

Le port par défaut est 18080. Si un autre programme l'utilise déjà, le script s'arrête avec un message. Pour en choisir un autre :

```bash
sudo TOMCAT_PORT=18081 ./scripts/install.sh
```

Le même numéro doit ensuite figurer dans la configuration du site web (voir plus bas). Il peut aussi être écrit dans `.env`.

## Ouvrir l'application sur internet (HTTPS)

Tomcat n'est pas fait pour être exposé directement. On place devant lui un serveur web (Apache ou nginx) qui gère le HTTPS.
Tant que l'accès ne se fait pas en HTTPS, les mots de passe circulent en clair et certaines protections (cookie sécurisé, en-tête HSTS) restent inactives.

### Avec Apache

Le fichier [`deploy/apache-todoplan.conf`](../deploy/apache-todoplan.conf) contient les lignes à ajouter.

```bash
sudo a2enmod proxy proxy_http headers
# Copier le contenu de deploy/apache-todoplan.conf dans le <VirtualHost *:443> de votre site,
# avant les autres règles (WordPress, etc.)
sudo apache2ctl configtest && sudo systemctl reload apache2
curl -i https://exemple.org/todoplan/health      # attendu : 200 {"status":"UP"}
```

Remplacez `exemple.org` par votre domaine. L'application est alors disponible à l'adresse `https://exemple.org/todoplan/`.

### Avec nginx

Utilisez [`deploy/nginx-todoplan.conf`](../deploy/nginx-todoplan.conf), puis obtenez un certificat avec `certbot`.

### Autres précautions

- Ouvrez seulement les ports 80 et 443 sur le pare-feu (par exemple `sudo ufw allow 80,443/tcp`).
- Activez les mises à jour de sécurité automatiques de Debian (`unattended-upgrades`).
- Pour masquer la version de Tomcat dans les pages d'erreur, ajoutez dans `/etc/tomcat10/server.xml`, dans l'élément `<Host>` :
  `<Valve className="org.apache.catalina.valves.ErrorReportValve" showReport="false" showServerInfo="false"/>`
- Supprimez l'application d'exemple de Tomcat si elle est présente : `/var/lib/tomcat10/webapps/ROOT`.

## Mettre à jour

```bash
git pull
sudo ./scripts/deploy.sh
```

## Sauvegarder et restaurer

```bash
# Sauvegarde (fichier daté dans /var/backups/todoplan, lisible par root seulement, 14 plus récentes conservées)
sudo ./scripts/backup.sh
KEEP=30 sudo ./scripts/backup.sh /autre/dossier       # garder 30 sauvegardes, dans un autre dossier

# Restauration (sur une base vide)
sudo gunzip -c /var/backups/todoplan/todoplan-AAAA-MM-JJ-HHMMSS.sql.gz | sudo -u postgres psql todoplan
```

La sauvegarde contient tout : comptes (mots de passe chiffrés), projets, tâches, réglages, logo et icône. **N'utilisez pas** un simple
`pg_dump > fichier` : le fichier créé serait lisible par tous les utilisateurs du serveur. Copiez les sauvegardes sur une autre machine
(une sauvegarde sur le même disque ne protège pas d'une panne). Ne les envoyez jamais sur GitHub : `.gitignore` bloque `*.sql.gz` et `*.dump`.

Pour une sauvegarde automatique chaque nuit à 3 h, ajoutez avec `sudo crontab -e` la ligne :

```
0 3 * * * /chemin/vers/todoplan/scripts/backup.sh
```

## Créer ou réinitialiser un compte

```bash
sudo ./scripts/create-user.sh nom-utilisateur USER      # utilisateur normal
sudo ./scripts/create-user.sh nom-utilisateur ADMIN     # administrateur
```

Si le compte existe déjà, son mot de passe et son rôle sont remplacés. L'identifiant contient 3 à 50 caractères : lettres minuscules, chiffres, `.`, `_` ou `-`.

## Surveiller

| Besoin | Commande |
|---|---|
| Voir les messages de l'application en direct | `journalctl -u tomcat10 -f` |
| Redémarrer | `sudo systemctl restart tomcat10` |
| Vérifier que tout fonctionne | `curl -i http://127.0.0.1:18080/todoplan/health` |

Quand une erreur survient, la page affiche un **numéro d'incident** de 8 caractères. Cherchez-le dans les messages (`journalctl -u tomcat10 | grep NUMERO`) pour trouver la cause.

## Migrer depuis l'ancienne version « WebBase »

Si une version 1.x (nommée WebBase) est installée, todoPlan s'installe à côté sans la toucher :

```bash
sudo ./scripts/install.sh                          # installe todoPlan
sudo ./scripts/migrate-from-webbase.sh             # copie les comptes (mêmes mots de passe) ; les anciennes notes deviennent des tâches
# Vérifiez todoPlan, puis remplacez dans la configuration Apache le bloc /webbase par celui de deploy/apache-todoplan.conf
sudo ./scripts/migrate-from-webbase.sh --purge-old # supprime WebBase (il faut taper SUPPRIMER pour confirmer)
```

## Problèmes courants

| Symptôme | Cause probable et solution |
|---|---|
| Tomcat ne démarre pas, `journalctl -u tomcat10` parle de `server.xml` | Fichier modifié à la main avec une erreur. Restaurer `/etc/tomcat10/server.xml.orig-todoplan` puis relancer `install.sh`. |
| Tomcat ne démarre pas, « Address already in use » | Le port est pris. `sudo ss -ltnp \| grep :18080` indique par qui ; relancer l'installation avec un autre `TOMCAT_PORT`. |
| `/health` répond 503 | La base de données est arrêtée ou son mot de passe n'est plus le bon : relancer `sudo ./scripts/install.sh`. |
| « Ressource JNDI introuvable » dans les messages | Le fichier `/etc/tomcat10/Catalina/localhost/todoplan.xml` manque : relancer `install.sh`. |
| `ClassNotFoundException: org.postgresql.Driver` | Le lien vers le pilote manque : `ls -l /usr/share/tomcat10/lib/postgresql.jar`, sinon relancer `install.sh`. |
| Apache répond « 503 Service Unavailable » sur `/todoplan/` | Tomcat est arrêté ou le port de la configuration Apache est faux. Tester `curl -i http://127.0.0.1:18080/todoplan/health`. |
| « Accès refusé ou session expirée » | La session a expiré : recharger la page et se reconnecter. |
| Le logo ou l'icône ne s'envoie pas | Fichier de plus de 512 Ko ou format non accepté (PNG, JPEG, GIF, WebP ou ICO). |
| `install.sh` refuse le fichier `.env` | Droits trop larges : `chmod 600 .env`. Ou valeur au mauvais format (message indiquant la ligne, jamais la valeur). |
| Un utilisateur désactivé ou rétrogradé a encore ses droits | Ils sont retirés au plus tard 60 secondes après le changement (revérification automatique). |
