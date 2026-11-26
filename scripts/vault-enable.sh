#!/usr/bin/env bash
# =============================================================================
# Fait passer une installation todoPlan EXISTANTE au mode « coffre-fort » : le mot de passe de la base de données
# est rangé dans le coffre OpenBao, et le fichier de contexte Tomcat est écrit par un agent OpenBao à partir du coffre.
#
# Usage :   sudo ./scripts/vault-enable.sh [--tools /chemin/openbao-debian] [--delete-old-password]
#
# Prérequis : todoPlan installé (install.sh) et un coffre OpenBao installé, initialisé et déverrouillé avec le projet
# « openbao-debian ». --tools indique où se trouve ce projet (sinon : variable OPENBAO_DEBIAN_DIR, ../openbao-debian,
# /opt/openbao-debian). Le mot de passe de l'administrateur du coffre est demandé UNE fois.
#
# Étapes :  1. compte « todoplan » dans le coffre (lecture seule de secret/todoplan) ;
#           2. mot de passe de la base copié dans le coffre ;
#           3. sauvegarde temporaire de l'ancien fichier de contexte ;
#           4. installation de l'agent OpenBao et de son service ;
#           5. vérification : fichier réécrit par l'agent, droits, mot de passe identique, todoPlan répond ;
#           6. si une vérification échoue : RETOUR EN ARRIÈRE automatique (ancien fichier remis, Tomcat redémarré).
# Pour revenir au mode normal plus tard :  sudo ./scripts/vault-disable.sh
# =============================================================================
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
# shellcheck source=lib-vault.sh
. "$ROOT/scripts/lib-vault.sh"

usage() { sed -n '2,21p' "${BASH_SOURCE[0]}" | sed 's/^# \{0,1\}//'; }

TOOLS="${OPENBAO_DEBIAN_DIR:-}"
DELETE_OLD=0
while [ $# -gt 0 ]; do
  case "$1" in
    --tools)               TOOLS="${2:-}"; shift 2 ;;
    --delete-old-password) DELETE_OLD=1; shift ;;
    -h|--help)             usage; exit 0 ;;
    *) echo "Erreur : option inconnue : $1 (voir --help)" >&2; exit 1 ;;
  esac
done

if [ -z "$TOOLS" ]; then
  for c in "$ROOT/../openbao-debian" /opt/openbao-debian; do
    if [ -x "$c/scripts/add-app.sh" ]; then TOOLS="$(cd "$c" && pwd)"; break; fi
  done
fi
[ -n "$TOOLS" ] && [ -x "$TOOLS/scripts/add-app.sh" ] && [ -f "$TOOLS/scripts/lib.sh" ] \
  || { echo "Erreur : projet « openbao-debian » introuvable. Indiquez son dossier : --tools /chemin/openbao-debian" >&2; exit 1; }
# shellcheck source=/dev/null
. "$TOOLS/scripts/lib.sh"

require_root
for c in bao jq curl systemctl sed shred; do need_cmd "$c" "installez-le"; done

PASSWORD_FILE="$TODOPLAN_ETC/db.password"
BACKUP="$TODOPLAN_ETC/todoplan.xml.avant-vault"
AGENT_DIR="$(app_dir "$VAULT_APP")"
CONTEXT_DIR="$(dirname "$TOMCAT_CONTEXT_FILE")"
PORT="$(tomcat_port)"

is_vault_managed && die "le mode coffre-fort est déjà activé (fichier $VAULT_FLAG). Pour en sortir : ./scripts/vault-disable.sh"
[ -s "$PASSWORD_FILE" ] || die "todoPlan ne semble pas installé ($PASSWORD_FILE introuvable) : lancez d'abord  sudo ./scripts/install.sh"
[ -f "$TOMCAT_CONTEXT_FILE" ] || die "fichier de contexte Tomcat introuvable ($TOMCAT_CONTEXT_FILE)."
getent group "$TOMCAT_GROUP" >/dev/null || die "le groupe « $TOMCAT_GROUP » n'existe pas (variable TOMCAT_GROUP)."
require_unsealed
ensure_admin

info "1/6 Compte « $VAULT_APP » dans le coffre"
"$TOOLS/scripts/add-app.sh" "$VAULT_APP"

info "2/6 Le mot de passe de la base est rangé dans le coffre"
"$TOOLS/scripts/secret-set.sh" "$VAULT_APP" "$VAULT_KEY" --file "$PASSWORD_FILE"
OLD_PW="$(<"$PASSWORD_FILE")"
STORED="$(bao kv get -mount=secret -field="$VAULT_KEY" "$VAULT_APP")"
[ "$STORED" = "$OLD_PW" ] || die "la valeur relue dans le coffre ne correspond pas : abandon (rien n'a été modifié côté todoPlan)."
STORED=""

info "3/6 Sauvegarde temporaire de l'ancien fichier de contexte"
install -m 600 "$TOMCAT_CONTEXT_FILE" "$BACKUP"

info "4/6 Installation de l'agent OpenBao"
vault_template_from_context "$ROOT/deploy/todoplan-context.xml.template" "$AGENT_DIR/todoplan-context.xml.ctmpl"
render_agent_config "$ROOT/deploy/vault/agent.hcl.template" "$AGENT_DIR/agent.hcl" "$BAO_ADDR" "$BAO_CACERT" \
  "$AGENT_DIR" "$TOMCAT_CONTEXT_FILE" "$TOMCAT_GROUP" "systemctl restart $TOMCAT_SERVICE" \
  || die "valeur de configuration non autorisée (caractères | & ou \\)."
chmod 644 "$AGENT_DIR/todoplan-context.xml.ctmpl"; chmod 640 "$AGENT_DIR/agent.hcl"
render_unit "$ROOT/deploy/vault/openbao-agent-todoplan.service.template" "$SYSTEMD_DIR/$AGENT_UNIT.service" "$AGENT_DIR" "$CONTEXT_DIR" \
  || die "valeur non autorisée pour le service systemd."

rollback() {
  warn "RETOUR EN ARRIÈRE : l'ancien fichier de contexte est remis en place."
  systemctl disable --now "$AGENT_UNIT" >/dev/null 2>&1 || true
  rm -f "$SYSTEMD_DIR/$AGENT_UNIT.service"
  systemctl daemon-reload >/dev/null 2>&1 || true
  if [ -f "$BACKUP" ]; then
    cp -f "$BACKUP" "$TOMCAT_CONTEXT_FILE"
    chown "root:$TOMCAT_GROUP" "$TOMCAT_CONTEXT_FILE"; chmod 640 "$TOMCAT_CONTEXT_FILE"
    systemctl restart "$TOMCAT_SERVICE" >/dev/null 2>&1 || true
    shred -u "$BACKUP" 2>/dev/null || rm -f "$BACKUP"
  fi
}

# Vérifications : chaque commande critique retourne explicitement en cas d'échec (set -e est inactif dans une fonction
# appelée dans une condition)
activate() {
  systemctl daemon-reload || return 1
  systemctl enable --now "$AGENT_UNIT" || return 1
  local i ok=0
  info "5/6 Attente de l'agent (jusqu'à 90 s)…"
  for ((i = 0; i < 90; i++)); do
    if grep -q "AGENT OPENBAO" "$TOMCAT_CONTEXT_FILE" 2>/dev/null; then ok=1; break; fi
    sleep 1
  done
  [ "$ok" -eq 1 ] || { warn "l'agent n'a pas écrit le fichier de contexte (journal : journalctl -u $AGENT_UNIT -n 30)."; return 1; }
  [ "$(stat -c '%a %G' "$TOMCAT_CONTEXT_FILE")" = "640 $TOMCAT_GROUP" ] \
    || { warn "droits inattendus sur $TOMCAT_CONTEXT_FILE : $(stat -c '%a %U:%G' "$TOMCAT_CONTEXT_FILE") (attendu 640, groupe $TOMCAT_GROUP)."; return 1; }
  [ "$(password_in_context_file "$TOMCAT_CONTEXT_FILE")" = "$OLD_PW" ] \
    || { warn "le mot de passe écrit par l'agent diffère de l'ancien."; return 1; }
  info "Fichier écrit par l'agent : droits et mot de passe corrects. Attente de todoPlan (jusqu'à 120 s)…"
  wait_todoplan_up "$PORT" 120 || { warn "todoPlan ne répond pas sur le port $PORT après le redémarrage."; return 1; }
}
if ! activate; then
  rollback
  die "l'activation a échoué ; todoPlan a été remis dans son état d'origine (mode normal)."
fi

info "6/6 Terminé"
( umask 022; printf 'Mot de passe de la base géré par OpenBao depuis le %s\nCoffre : %s\n' "$(date +%F)" "$BAO_ADDR" > "$VAULT_FLAG" )
shred -u "$BACKUP" 2>/dev/null || rm -f "$BACKUP"

ANSWER=""
if [ "$DELETE_OLD" -eq 1 ]; then
  ANSWER="oui"
elif [ -t 0 ]; then
  read_line "Effacer maintenant l'ancien fichier du mot de passe ($PASSWORD_FILE), devenu inutile ? [oui/N] "
  ANSWER="$REPLY_LINE"
fi
if [ "$ANSWER" = "oui" ]; then
  shred -u "$PASSWORD_FILE"
  info "Ancien fichier de mot de passe effacé."
else
  warn "l'ancien fichier $PASSWORD_FILE contient toujours le mot de passe : effacez-le (shred -u) quand vous êtes satisfait."
fi
OLD_PW=""

cat <<MSG

todoPlan est en mode coffre-fort.
  - Le mot de passe de la base est dans le coffre : secret/$VAULT_APP, clé $VAULT_KEY.
  - Le fichier $TOMCAT_CONTEXT_FILE est écrit par le service $AGENT_UNIT (ne le modifiez pas à la main).
  - Après un redémarrage du serveur, déverrouillez le coffre : $TOOLS/scripts/unseal.sh
    (todoPlan redémarre normalement avec le dernier fichier écrit ; seuls les changements de secret attendent).
  - Mises à jour de todoPlan : ./scripts/deploy.sh comme d'habitude. install.sh respecte ce mode.
  - Changer le mot de passe : $TOOLS/scripts/secret-set.sh $VAULT_APP $VAULT_KEY --generate, puis modifiez-le aussi dans
    PostgreSQL (\\password todoplan) ; l'agent met à jour le fichier et redémarre Tomcat dans la minute.
  - Pensez à sauvegarder /etc/openbao-agent (identifiants de l'agent) en plus du coffre.
  - Retour au mode normal : sudo $ROOT/scripts/vault-disable.sh
MSG
