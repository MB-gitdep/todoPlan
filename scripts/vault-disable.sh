#!/usr/bin/env bash
# =============================================================================
# Fait sortir todoPlan du mode « coffre-fort » : le mot de passe de la base est relu dans le coffre et réécrit dans
# /etc/todoplan/db.password, le fichier de contexte Tomcat est réécrit directement (sans agent), et le service de
# l'agent est supprimé. Le coffre n'est pas modifié (le secret y reste ; voir plus bas pour le supprimer).
#
# Usage :   sudo ./scripts/vault-disable.sh [--tools /chemin/openbao-debian]
# Le coffre doit être déverrouillé ; le mot de passe de son administrateur est demandé.
# =============================================================================
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
# shellcheck source=lib-vault.sh
. "$ROOT/scripts/lib-vault.sh"

TOOLS="${OPENBAO_DEBIAN_DIR:-}"
while [ $# -gt 0 ]; do
  case "$1" in
    --tools)   TOOLS="${2:-}"; shift 2 ;;
    -h|--help) sed -n '2,10p' "${BASH_SOURCE[0]}" | sed 's/^# \{0,1\}//'; exit 0 ;;
    *) echo "Erreur : option inconnue : $1" >&2; exit 1 ;;
  esac
done
if [ -z "$TOOLS" ]; then
  for c in "$ROOT/../openbao-debian" /opt/openbao-debian; do
    if [ -x "$c/scripts/add-app.sh" ]; then TOOLS="$(cd "$c" && pwd)"; break; fi
  done
fi
[ -n "$TOOLS" ] && [ -f "$TOOLS/scripts/lib.sh" ] \
  || { echo "Erreur : projet « openbao-debian » introuvable. Indiquez son dossier : --tools /chemin/openbao-debian" >&2; exit 1; }
# shellcheck source=/dev/null
. "$TOOLS/scripts/lib.sh"

require_root
for c in bao jq curl systemctl sed; do need_cmd "$c" "installez-le"; done
is_vault_managed || die "le mode coffre-fort n'est pas activé (fichier $VAULT_FLAG absent)."
require_unsealed
ensure_admin

PORT="$(tomcat_port)"
info "Lecture du mot de passe dans le coffre"
PW="$(bao kv get -mount=secret -field="$VAULT_KEY" "$VAULT_APP")" || die "lecture impossible dans le coffre."
[ -n "$PW" ] || die "mot de passe vide dans le coffre : abandon."
if ! [[ "$PW" =~ ^[A-Za-z0-9]+$ ]]; then
  warn "ce mot de passe contient des caractères spéciaux : le fichier de contexte sera correctement échappé, mais"
  warn "install.sh de todoPlan ne gère que les mots de passe en lettres et chiffres. Régénérez-en un avant de relancer install.sh."
fi

info "Arrêt de l'agent et suppression de son service"
systemctl disable --now "$AGENT_UNIT" >/dev/null 2>&1 || true
rm -f "$SYSTEMD_DIR/$AGENT_UNIT.service"
systemctl daemon-reload

info "Réécriture du mot de passe et du fichier de contexte"
install -d -m 700 "$TODOPLAN_ETC"
( umask 077; printf '%s' "$PW" > "$TODOPLAN_ETC/db.password" )
printf '%s\n' "$PW" | render_context_file "$ROOT/deploy/todoplan-context.xml.template" "$TOMCAT_CONTEXT_FILE"
chown "root:$TOMCAT_GROUP" "$TOMCAT_CONTEXT_FILE"; chmod 640 "$TOMCAT_CONTEXT_FILE"
PW=""
rm -f "$VAULT_FLAG"

info "Redémarrage de Tomcat"
systemctl restart "$TOMCAT_SERVICE"
if wait_todoplan_up "$PORT" 120; then
  info "todoPlan répond : retour au mode normal terminé."
else
  warn "todoPlan ne répond pas sur le port $PORT : vérifiez  journalctl -u $TOMCAT_SERVICE -n 50"
fi
cat <<MSG

Le secret reste dans le coffre. Pour le supprimer (et le compte de l'application) :
  sudo $TOOLS/scripts/add-app.sh $VAULT_APP --remove --delete-secrets
MSG
