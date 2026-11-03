#!/usr/bin/env bash
# =============================================================================
# Reprend les données de l'ancienne application WebBase dans todoPlan :
#   - comptes utilisateurs (mots de passe déjà hachés : rien n'est à ressaisir) ;
#   - anciennes « notes » -> tâches (titre, description, date de création), sans projet.
#
# Usage :   sudo ./scripts/migrate-from-webbase.sh                 (1) copie les données
#           sudo ./scripts/migrate-from-webbase.sh --purge-old     (2) supprime WebBase, APRÈS vérification
#                                                                      de todoPlan (étape séparée, sur confirmation)
#
# Prérequis : todoPlan installé (scripts/install.sh). L'ancienne base « webbase » n'est jamais
# modifiée par la copie. La copie est refusée si todoPlan contient déjà des tâches (évite les
# doublons en cas de double lancement).
# =============================================================================
set -euo pipefail

OLD_DB="webbase"
NEW_DB="todoplan"
PURGE=0
[ "${1:-}" = "--purge-old" ] && PURGE=1

if [ "$(id -u)" -ne 0 ]; then
  echo "Ce script doit être lancé en root : sudo $0" >&2
  exit 1
fi

psql_pg() { runuser -u postgres -- psql -v ON_ERROR_STOP=1 "$@"; }
db_exists() { [ "$(psql_pg -d postgres -tAc "SELECT 1 FROM pg_database WHERE datname='$1'")" = "1" ]; }

copy_data() {
  if ! db_exists "$OLD_DB"; then
    echo "Aucune base '${OLD_DB}' trouvée : rien à migrer."
    exit 0
  fi
  if ! db_exists "$NEW_DB"; then
    echo "La base '${NEW_DB}' n'existe pas : lancez d'abord scripts/install.sh." >&2
    exit 1
  fi
  if [ "$(psql_pg -d "$NEW_DB" -tAc "SELECT count(*) FROM task")" != "0" ]; then
    echo "La base '${NEW_DB}' contient déjà des tâches : migration annulée (pour éviter les doublons)." >&2
    exit 1
  fi

  echo "==> Copie des comptes et des notes"
  # Tables temporaires de transit (supprimées à la fin), alimentées par un « tube » entre deux psql
  psql_pg -d "$NEW_DB" <<'SQL'
DROP TABLE IF EXISTS _import_users, _import_notes;
CREATE TABLE _import_users (username text, password_hash text, role text, enabled boolean, created_at timestamptz);
CREATE TABLE _import_notes (username text, title text, content text, created_at timestamptz);
SQL

  psql_pg -d "$OLD_DB" -c "COPY (SELECT username, password_hash, role, enabled, created_at FROM app_user) TO STDOUT" \
    | psql_pg -d "$NEW_DB" -c "COPY _import_users FROM STDIN"
  psql_pg -d "$OLD_DB" -c "COPY (SELECT u.username, n.title, n.content, n.created_at FROM note n JOIN app_user u ON u.id = n.owner_id) TO STDOUT" \
    | psql_pg -d "$NEW_DB" -c "COPY _import_notes FROM STDIN"

  psql_pg -d "$NEW_DB" <<'SQL'
INSERT INTO app_user (username, password_hash, role, enabled, created_at)
  SELECT username, password_hash, role, enabled, created_at FROM _import_users
  ON CONFLICT (username) DO NOTHING;
INSERT INTO task (owner_id, title, description, created_at)
  SELECT u.id, n.title, n.content, n.created_at
  FROM _import_notes n JOIN app_user u ON u.username = n.username;
DROP TABLE _import_users, _import_notes;
SQL

  echo "Terminé : $(psql_pg -d "$NEW_DB" -tAc "SELECT count(*) FROM app_user") compte(s) et" \
       "$(psql_pg -d "$NEW_DB" -tAc "SELECT count(*) FROM task") tâche(s) dans todoPlan."
  echo "WebBase est toujours installé. Vérifiez todoPlan (connexion, tâches), puis supprimez WebBase avec :"
  echo "  sudo $0 --purge-old"
}

purge_old() {
  if ! db_exists "$NEW_DB" || [ "$(psql_pg -d "$NEW_DB" -tAc "SELECT count(*) FROM app_user")" = "0" ]; then
    echo "todoPlan ne contient aucun compte : suppression refusée (migrez d'abord)." >&2
    exit 1
  fi
  echo "ATTENTION : suppression DÉFINITIVE de WebBase (application, base de données, secrets)."
  read -rp "Tapez SUPPRIMER pour confirmer : " CONFIRM
  if [ "$CONFIRM" != "SUPPRIMER" ]; then
    echo "Suppression annulée."
    exit 0
  fi
  rm -f /var/lib/tomcat10/webapps/webbase.war /etc/tomcat10/Catalina/localhost/webbase.xml
  rm -rf /var/lib/tomcat10/webapps/webbase
  psql_pg -d postgres -c "DROP DATABASE IF EXISTS ${OLD_DB}"
  psql_pg -d postgres -c "DROP ROLE IF EXISTS ${OLD_DB}"
  rm -rf /etc/webbase
  rm -f /etc/tomcat10/server.xml.orig-webbase
  systemctl restart tomcat10
  echo "WebBase supprimé. Pensez à retirer le bloc /webbase de la configuration Apache."
}

if [ "$PURGE" -eq 1 ]; then
  purge_old
else
  copy_data
fi
