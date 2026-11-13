# Installation et exploitation

Ce document complète le [README](../README.md) : ouvrir l'application sur internet, restaurer une sauvegarde, résoudre un problème.

## Ce que fait `scripts/install.sh`

1. Installe Java, Tomcat 10, PostgreSQL, Maven et le pilote de base de données.
2. Génère un mot de passe pour la base de données et le range dans `/etc/todoplan/db.password` (lisible par l'administrateur seulement).
3. Crée la base `todoplan` et un compte de base de données qui n'a que les droits de lecture et d'écriture (il ne peut pas supprimer de table).
4. Configure Tomcat : port 18080, accessible uniquement depuis le serveur. Une copie de l'ancien `server.xml` est gardée dans `server.xml.orig-todoplan`.
5. Compile l'application, lance les tests et la déploie.

### Changer le port

Le port par défaut est 18080. Si un autre programme l'utilise déjà, le script s'arrête avec un message. Pour en choisir un autre :

```bash
sudo TOMCAT_PORT=18081 ./scripts/install.sh
```

Le même numéro doit ensuite figurer dans la configuration du site web (voir plus bas).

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
# Sauvegarde
sudo -u postgres pg_dump todoplan | gzip > todoplan-$(date +%F).sql.gz

# Restauration (sur une base vide)
gunzip -c todoplan-AAAA-MM-JJ.sql.gz | sudo -u postgres psql todoplan
```

La sauvegarde contient tout : comptes, projets, tâches, réglages, logo et icône. Gardez-en une copie sur une autre machine.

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
