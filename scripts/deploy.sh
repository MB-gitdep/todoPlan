#!/usr/bin/env bash
# =============================================================================
# Compile todoPlan (tests inclus) et déploie le WAR dans Tomcat.
# Usage :   sudo ./scripts/deploy.sh      (mise à jour après un git pull)
# Les tests unitaires s'exécutent pendant "mvn package" : s'ils échouent, rien n'est déployé.
# =============================================================================
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
WEBAPPS="/var/lib/tomcat10/webapps"

if [ "$(id -u)" -ne 0 ]; then
  echo "Ce script doit être lancé en root : sudo $0" >&2
  exit 1
fi

cd "$ROOT"

# On compile avec l'utilisateur qui a lancé sudo (pas en root) quand c'est possible :
# un build n'a pas besoin de privilèges.
if [ -n "${SUDO_USER:-}" ] && [ "$SUDO_USER" != "root" ]; then
  runuser -u "$SUDO_USER" -- mvn -B -q clean package
else
  mvn -B -q clean package
fi

# Mise à jour du schéma de la base : db/schema.sql est idempotent (CREATE ... IF NOT EXISTS), donc sans danger
# à rejouer. Indispensable quand une nouvelle version ajoute des tables (ex. réglages et images en 2.1.0).
# Fait APRÈS la compilation réussie : si le build échoue, la base n'est pas touchée.
echo "==> Mise à jour du schéma de la base"
# (les avis « existe déjà » sont masqués par client_min_messages ; une vraie erreur arrête le script grâce à set -e)
runuser -u postgres -- env PGOPTIONS="-c client_min_messages=warning" psql -q -v ON_ERROR_STOP=1 -d todoplan < "$ROOT/db/schema.sql"
runuser -u postgres -- psql -q -v ON_ERROR_STOP=1 -d todoplan <<'SQL'
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO todoplan;
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO todoplan;
SQL

install -o root -g tomcat -m 640 target/todoplan.war "${WEBAPPS}/todoplan.war"
systemctl restart tomcat10

echo "todoPlan déployé. Journaux : journalctl -u tomcat10 -f"
