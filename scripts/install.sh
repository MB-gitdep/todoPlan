#!/usr/bin/env bash
# =============================================================================
# Installation de WebBase sur Debian 12 / 13 (Tomcat 10.1, PostgreSQL, JDK).
#
# Usage (depuis la racine du projet) :   sudo ./scripts/install.sh
#
# Ce script est IDEMPOTENT : on peut le relancer sans danger (mise à jour comprise).
# Il : 1) installe les paquets, 2) crée la base et un compte SQL aux droits minimaux,
#      3) génère le mot de passe de la base (jamais affiché ni committé),
#      4) configure Tomcat, 5) compile et déploie l'application.
# =============================================================================
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
DB_NAME="webbase"
DB_USER="webbase"
SECRET_DIR="/etc/webbase"
SECRET_FILE="${SECRET_DIR}/db.password"
CONTEXT_FILE="/etc/tomcat10/Catalina/localhost/webbase.xml"

if [ "$(id -u)" -ne 0 ]; then
  echo "Ce script doit être lancé en root : sudo $0" >&2
  exit 1
fi

if ! grep -qiE '^(ID=debian|ID_LIKE=.*debian)' /etc/os-release; then
  echo "Attention : ce script est prévu pour Debian." >&2
fi

echo "==> 1/5 Installation des paquets"
apt-get update -qq
apt-get install -y --no-install-recommends \
  default-jdk-headless maven tomcat10 postgresql libpostgresql-jdbc-java openssl

# Le pilote JDBC doit être visible de Tomcat (la ressource JNDI est créée par Tomcat, pas par le WAR)
ln -sf /usr/share/java/postgresql.jar /usr/share/tomcat10/lib/postgresql.jar

systemctl enable --now postgresql

echo "==> 2/5 Mot de passe de la base"
install -d -m 700 "$SECRET_DIR"
if [ ! -s "$SECRET_FILE" ]; then
  # 32 caractères alphanumériques aléatoires (pas de caractère spécial : sûr dans le XML et le SQL)
  umask 077
  openssl rand -base64 48 | tr -dc 'A-Za-z0-9' | head -c 32 > "$SECRET_FILE"
fi
DB_PASSWORD="$(cat "$SECRET_FILE")"

echo "==> 3/5 Base de données PostgreSQL"
# Rôle et base créés seulement s'ils n'existent pas. \gexec exécute la requête générée.
# Le rôle applicatif n'a QUE des droits de lecture/écriture : pas de DROP, pas de CREATE.
runuser -u postgres -- psql -v ON_ERROR_STOP=1 -v pw="$DB_PASSWORD" <<SQL
SELECT format('CREATE ROLE ${DB_USER} LOGIN PASSWORD %L', :'pw')
  WHERE NOT EXISTS (SELECT FROM pg_roles WHERE rolname = '${DB_USER}') \gexec
ALTER ROLE ${DB_USER} PASSWORD :'pw';
SELECT 'CREATE DATABASE ${DB_NAME}'
  WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = '${DB_NAME}') \gexec
REVOKE ALL ON DATABASE ${DB_NAME} FROM PUBLIC;
GRANT CONNECT ON DATABASE ${DB_NAME} TO ${DB_USER};
SQL

# Le schéma est créé par "postgres" (propriétaire), puis on accorde les droits minimaux
runuser -u postgres -- psql -v ON_ERROR_STOP=1 -d "$DB_NAME" < "$ROOT/db/schema.sql"
runuser -u postgres -- psql -v ON_ERROR_STOP=1 -d "$DB_NAME" <<SQL
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO ${DB_USER};
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO ${DB_USER};
SQL

echo "==> 4/5 Configuration de Tomcat"
install -d /etc/tomcat10/Catalina/localhost
umask 027
sed "s|@DB_PASSWORD@|${DB_PASSWORD}|" "$ROOT/deploy/webbase-context.xml.template" > "$CONTEXT_FILE"
chown root:tomcat "$CONTEXT_FILE"
chmod 640 "$CONTEXT_FILE"

echo "==> 5/5 Compilation et déploiement"
"$ROOT/scripts/deploy.sh"

cat <<MSG

Installation terminée.

  Application : http://localhost:8080/webbase/
  Santé       : http://localhost:8080/webbase/health

Étape suivante : créer le premier compte administrateur :
  sudo ${ROOT}/scripts/create-user.sh admin ADMIN

Recommandations de production (voir README.md) :
  - mettre un proxy HTTPS devant Tomcat (deploy/nginx-webbase.conf) ;
  - limiter le connecteur Tomcat à 127.0.0.1 ;
  - supprimer les applications d'exemple de Tomcat si présentes.
MSG
