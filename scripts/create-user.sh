#!/usr/bin/env bash
# =============================================================================
# Crée un compte todoPlan, ou réinitialise le mot de passe / le rôle s'il existe déjà.
#
# Usage :   sudo ./scripts/create-user.sh <identifiant> [USER|ADMIN]
# Exemple : sudo ./scripts/create-user.sh admin ADMIN
#
# Le mot de passe est saisi en mode masqué, transmis au hacheur Java par l'entrée standard
# (jamais en argument de commande, visible dans "ps"), puis seule l'EMPREINTE est stockée.
# =============================================================================
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
DB_NAME="todoplan"

if [ "$(id -u)" -ne 0 ]; then
  echo "Ce script doit être lancé en root : sudo $0 ..." >&2
  exit 1
fi

USERNAME="${1:-}"
ROLE="${2:-USER}"

if ! [[ "$USERNAME" =~ ^[a-z0-9._-]{3,50}$ ]]; then
  echo "Identifiant invalide : 3 à 50 caractères parmi a-z 0-9 . _ -  (minuscules)." >&2
  exit 1
fi
if [ "$ROLE" != "USER" ] && [ "$ROLE" != "ADMIN" ]; then
  echo "Rôle invalide : USER ou ADMIN." >&2
  exit 1
fi

# Classes du hacheur : application déployée, sinon dossier de compilation local
if [ -d /var/lib/tomcat10/webapps/todoplan/WEB-INF/classes ]; then
  CLASSES=/var/lib/tomcat10/webapps/todoplan/WEB-INF/classes
elif [ -d "$ROOT/target/classes" ]; then
  CLASSES="$ROOT/target/classes"
else
  echo "Application non compilée : lancez d'abord scripts/deploy.sh." >&2
  exit 1
fi

read -rsp "Mot de passe (12 caractères minimum) : " PASSWORD; echo
read -rsp "Confirmez le mot de passe : " CONFIRM; echo

if [ "$PASSWORD" != "$CONFIRM" ]; then
  echo "Les mots de passe ne correspondent pas." >&2
  exit 1
fi
if [ "${#PASSWORD}" -lt 12 ] || [ "${#PASSWORD}" -gt 128 ]; then
  echo "Le mot de passe doit contenir entre 12 et 128 caractères." >&2
  exit 1
fi

HASH="$(printf '%s\n' "$PASSWORD" | java -cp "$CLASSES" fr.exemple.todoplan.security.PasswordHasher)"
unset PASSWORD CONFIRM

# Le SQL est envoyé à psql par l'entrée standard (jamais en argument de commande : les arguments sont visibles
# de tous les utilisateurs du serveur avec « ps »). Chaque valeur est mise entre apostrophes avec les apostrophes
# doublées (règle SQL) : aucune injection possible, même avec une valeur inattendue.
sql_quote() { local v="${1//\'/\'\'}"; printf "'%s'" "$v"; }
printf '%s\n' "INSERT INTO app_user (username, password_hash, role) VALUES ($(sql_quote "$USERNAME"), $(sql_quote "$HASH"), $(sql_quote "$ROLE")) ON CONFLICT (username) DO UPDATE SET password_hash = EXCLUDED.password_hash, role = EXCLUDED.role, enabled = TRUE;" \
  | runuser -u postgres -- psql -q -v ON_ERROR_STOP=1 -d "$DB_NAME"
unset HASH

echo "Compte '${USERNAME}' (${ROLE}) créé ou mis à jour."
