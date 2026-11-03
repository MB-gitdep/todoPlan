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

install -o root -g tomcat -m 640 target/todoplan.war "${WEBAPPS}/todoplan.war"
systemctl restart tomcat10

echo "todoPlan déployé. Journaux : journalctl -u tomcat10 -f"
