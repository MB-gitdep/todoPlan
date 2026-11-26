#!/usr/bin/env bash
# =============================================================================
# Installation de todoPlan sur Debian 12 / 13 (Tomcat 10.1, PostgreSQL, JDK).
#
# Usage (depuis la racine du projet) :   sudo ./scripts/install.sh
#
# Ce script est IDEMPOTENT : on peut le relancer sans danger (mise à jour comprise).
# Port de Tomcat : 18080 par défaut (le 8080 est souvent pris par une autre application).
# Pour en choisir un autre :   sudo TOMCAT_PORT=18081 ./scripts/install.sh
# Réglages facultatifs aussi dans un fichier .env (copie de .env.example, droits 600, jamais envoyé sur GitHub).
# Tomcat n'écoute que sur 127.0.0.1 : seul le proxy Apache/nginx de la même machine le joint.
# Il : 1) installe les paquets, 2) crée la base et un compte SQL aux droits minimaux,
#      3) génère le mot de passe de la base (jamais affiché ni committé),
#      4) configure Tomcat, 5) compile et déploie l'application.
# =============================================================================
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
DB_NAME="todoplan"
DB_USER="todoplan"
# Réglages facultatifs : variable d'environnement, ou fichier .env (voir .env.example, jamais envoyé sur GitHub)
TOMCAT_PORT="${TOMCAT_PORT:-}"
DB_PASSWORD="${DB_PASSWORD:-}"
SERVER_XML="/etc/tomcat10/server.xml"
SECRET_DIR="/etc/todoplan"
SECRET_FILE="${SECRET_DIR}/db.password"
CONTEXT_FILE="/etc/tomcat10/Catalina/localhost/todoplan.xml"

if [ "$(id -u)" -ne 0 ]; then
  echo "Ce script doit être lancé en root : sudo $0" >&2
  exit 1
fi

# Lecture sécurisée du fichier .env (refusé s'il est lisible par d'autres, jamais exécuté)
# shellcheck source=lib-env.sh
. "$ROOT/scripts/lib-env.sh"
load_env_file "$ROOT/.env" || exit 1
TOMCAT_PORT="${TOMCAT_PORT:-18080}"

# Mode coffre-fort (scripts/vault-enable.sh) : le mot de passe de la base est géré par OpenBao ; install.sh ne doit
# alors NI le régénérer NI réécrire le fichier de contexte Tomcat (écrit par l'agent OpenBao).
# shellcheck source=lib-vault.sh
. "$ROOT/scripts/lib-vault.sh"
VAULT_MANAGED=0
if is_vault_managed; then VAULT_MANAGED=1; fi

if ! grep -qiE '^(ID=debian|ID_LIKE=.*debian)' /etc/os-release; then
  echo "Attention : ce script est prévu pour Debian." >&2
fi

# Le port choisi ne doit pas être déjà utilisé par une autre application (sauf par Tomcat lui-même)
if ss -ltnH "sport = :${TOMCAT_PORT}" 2>/dev/null | grep -q . \
   && ! ss -ltnpH "sport = :${TOMCAT_PORT}" 2>/dev/null | grep -q java; then
  echo "Le port ${TOMCAT_PORT} est déjà utilisé par une autre application." >&2
  echo "Relancez avec un port libre :  sudo TOMCAT_PORT=18081 $0" >&2
  exit 1
fi

echo "==> 1/5 Installation des paquets"
apt-get update -qq

# Empêche le démarrage automatique des services pendant l'installation : Tomcat démarrerait
# sur son port par défaut (8080) avant qu'on l'ait reconfiguré, et entrerait en conflit.
printf '#!/bin/sh\nexit 101\n' > /usr/sbin/policy-rc.d
chmod +x /usr/sbin/policy-rc.d
trap 'rm -f /usr/sbin/policy-rc.d' EXIT
apt-get install -y --no-install-recommends \
  default-jdk-headless maven tomcat10 postgresql libpostgresql-jdbc-java openssl

rm -f /usr/sbin/policy-rc.d

# Le pilote JDBC doit être visible de Tomcat (la ressource JNDI est créée par Tomcat, pas par le WAR)
ln -sf /usr/share/java/postgresql.jar /usr/share/tomcat10/lib/postgresql.jar

systemctl enable --now postgresql

if [ "$VAULT_MANAGED" -eq 1 ]; then
  echo "==> 2/5 Mot de passe de la base : géré par le coffre-fort OpenBao (inchangé)"
  [ -z "$DB_PASSWORD" ] || echo "Attention : DB_PASSWORD du fichier .env est ignoré (mode coffre-fort)." >&2
  DB_PASSWORD=""
else
  echo "==> 2/5 Mot de passe de la base"
  install -d -m 700 "$SECRET_DIR"
  # Les fichiers secrets sont créés dans un sous-shell avec umask 077 : jamais lisibles par d'autres, même une seconde.
  if [ -n "$DB_PASSWORD" ]; then
    # Mot de passe choisi dans le fichier .env : on l'enregistre à la place d'un mot de passe généré
    ( umask 077; printf '%s' "$DB_PASSWORD" > "$SECRET_FILE" )
  elif [ ! -s "$SECRET_FILE" ]; then
    # 32 caractères alphanumériques aléatoires (pas de caractère spécial : sûr dans le XML et le SQL)
    ( umask 077; openssl rand -base64 48 | tr -dc 'A-Za-z0-9' | head -c 32 > "$SECRET_FILE" )
  fi
  chmod 600 "$SECRET_FILE"
  DB_PASSWORD="$(cat "$SECRET_FILE")"
fi

echo "==> 3/5 Base de données PostgreSQL"
if [ "$VAULT_MANAGED" -eq 1 ]; then
  # Mode coffre-fort : le rôle existe déjà et son mot de passe est celui du coffre. On ne le touche JAMAIS ici
  # (le changer casserait la connexion de todoPlan). On crée seulement la base si elle manque et on règle les droits.
  [ "$(runuser -u postgres -- psql -tAc "SELECT 1 FROM pg_roles WHERE rolname='${DB_USER}'")" = "1" ] \
    || { echo "Erreur : le rôle PostgreSQL ${DB_USER} n'existe pas alors que le mode coffre-fort est actif." >&2; \
         echo "Désactivez ce mode (sudo ./scripts/vault-disable.sh) puis relancez l'installation." >&2; exit 1; }
  runuser -u postgres -- psql -v ON_ERROR_STOP=1 <<SQL
SELECT 'CREATE DATABASE ${DB_NAME}'
  WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = '${DB_NAME}') \gexec
REVOKE ALL ON DATABASE ${DB_NAME} FROM PUBLIC;
GRANT CONNECT ON DATABASE ${DB_NAME} TO ${DB_USER};
SQL
else
# Rôle et base créés seulement s'ils n'existent pas. \gexec exécute la requête générée.
# Le rôle applicatif n'a QUE des droits de lecture/écriture : pas de DROP, pas de CREATE.
# Le mot de passe est transmis dans le texte envoyé à psql (entrée standard), et NON en argument de commande :
# les arguments sont visibles de tous les utilisateurs du serveur (commande « ps »), l'entrée standard ne l'est pas.
runuser -u postgres -- psql -v ON_ERROR_STOP=1 <<SQL
\set pw '${DB_PASSWORD}'
SELECT format('CREATE ROLE ${DB_USER} LOGIN PASSWORD %L', :'pw')
  WHERE NOT EXISTS (SELECT FROM pg_roles WHERE rolname = '${DB_USER}') \gexec
ALTER ROLE ${DB_USER} PASSWORD :'pw';
SELECT 'CREATE DATABASE ${DB_NAME}'
  WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = '${DB_NAME}') \gexec
REVOKE ALL ON DATABASE ${DB_NAME} FROM PUBLIC;
GRANT CONNECT ON DATABASE ${DB_NAME} TO ${DB_USER};
SQL
fi

# Le schéma est créé par "postgres" (propriétaire), puis on accorde les droits minimaux
runuser -u postgres -- psql -v ON_ERROR_STOP=1 -d "$DB_NAME" < "$ROOT/db/schema.sql"
runuser -u postgres -- psql -v ON_ERROR_STOP=1 -d "$DB_NAME" <<SQL
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO ${DB_USER};
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO ${DB_USER};
SQL

echo "==> 4/5 Configuration de Tomcat (port ${TOMCAT_PORT}, accès local uniquement)"
# Sauvegarde unique de server.xml, puis changement du port et de l'adresse d'écoute du connecteur HTTP
# (si la sauvegarde de l'ancienne installation WebBase existe, on la reprend : c'est le vrai fichier d'origine)
if [ ! -f "${SERVER_XML}.orig-todoplan" ]; then
  if [ -f "${SERVER_XML}.orig-webbase" ]; then
    cp -p "${SERVER_XML}.orig-webbase" "${SERVER_XML}.orig-todoplan"
  else
    cp -p "$SERVER_XML" "${SERVER_XML}.orig-todoplan"
  fi
fi
# On reconstruit le connecteur HTTP/1.1 : tout attribut "address" existant (ajouté à la main, par exemple)
# est retiré avant d'ajouter le nôtre, pour ne jamais avoir deux "address" (Tomcat refuserait de démarrer).
TOMCAT_PORT="$TOMCAT_PORT" perl -0pi -e 's/<Connector port="\d+"((?:[^>]*?)\bprotocol="HTTP\/1\.1"[^>]*)>/my $r = $1; $r =~ s{\s+address="[^"]*"}{}g; "<Connector port=\"$ENV{TOMCAT_PORT}\" address=\"127.0.0.1\"$r>"/e' "$SERVER_XML"
if ! grep -q "port=\"${TOMCAT_PORT}\" address=\"127.0.0.1\" protocol=\"HTTP/1.1\"" "$SERVER_XML"; then
  echo "Impossible de modifier automatiquement ${SERVER_XML} : éditez le <Connector ... protocol=\"HTTP/1.1\"> à la main" >&2
  echo "(port=\"${TOMCAT_PORT}\" address=\"127.0.0.1\") puis relancez ce script." >&2
  exit 1
fi
install -d /etc/tomcat10/Catalina/localhost
if [ "$VAULT_MANAGED" -eq 1 ]; then
  echo "Fichier de contexte Tomcat : écrit par l'agent OpenBao (inchangé)."
else
  # Insertion du mot de passe avec les fonctions internes de bash (printf) : il n'apparaît jamais dans la liste des
  # processus, contrairement à un argument de « sed ». Fichier créé en 640 dès le départ (umask 027).
  TEMPLATE="$(<"$ROOT/deploy/todoplan-context.xml.template")"
  ( umask 027; printf '%s\n' "${TEMPLATE//@DB_PASSWORD@/$DB_PASSWORD}" > "$CONTEXT_FILE" )
  chown root:tomcat "$CONTEXT_FILE"
  chmod 640 "$CONTEXT_FILE"
fi

unset DB_PASSWORD TEMPLATE   # le secret ne reste pas en mémoire dans la suite du script

echo "==> 5/5 Compilation et déploiement"
"$ROOT/scripts/deploy.sh"

cat <<MSG

Installation terminée.

  Application : http://127.0.0.1:${TOMCAT_PORT}/todoplan/  (depuis ce serveur)
  Santé       : http://127.0.0.1:${TOMCAT_PORT}/todoplan/health

Étape suivante : créer le premier compte administrateur (ou reprendre les données de l'ancienne
application WebBase avec scripts/migrate-from-webbase.sh) :
  sudo ${ROOT}/scripts/create-user.sh admin ADMIN

Recommandations de production (voir README.md) :
  - mettre un proxy HTTPS devant Tomcat (deploy/nginx-todoplan.conf) ;
  - le proxy doit pointer vers le port ${TOMCAT_PORT} (deploy/apache-todoplan.conf) ;
  - supprimer les applications d'exemple de Tomcat si présentes.
MSG
