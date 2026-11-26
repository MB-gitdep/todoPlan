#!/usr/bin/env bash
# shellcheck disable=SC2034  # variables utilisées par les scripts qui « sourcent » ce fichier
# =============================================================================
# Fonctions du mode « coffre-fort » (OpenBao) de todoPlan. Ce fichier se « source » (install.sh, vault-enable.sh,
# vault-disable.sh) ; il ne se lance pas.
#
# En mode coffre-fort, le mot de passe de la base de données est stocké dans le coffre (secret/todoplan, clé
# DB_PASSWORD) et le fichier de contexte Tomcat est écrit par un agent OpenBao. Un fichier-témoin
# (/etc/todoplan/vault-managed) indique ce mode à install.sh, qui ne doit alors ni régénérer le mot de passe
# ni réécrire le fichier de contexte.
# =============================================================================

# Dans bash 5.2, un « & » dans le texte de remplacement d'une substitution ${variable//motif/remplacement} est
# interprété (il représente le texte trouvé). On le désactive : nos remplacements contiennent des « & » (XML).
shopt -u patsub_replacement 2>/dev/null || true

TODOPLAN_ETC="${TODOPLAN_ETC:-/etc/todoplan}"
TOMCAT_CONTEXT_FILE="${TOMCAT_CONTEXT_FILE:-/etc/tomcat10/Catalina/localhost/todoplan.xml}"
TOMCAT_GROUP="${TOMCAT_GROUP:-tomcat}"
TOMCAT_SERVICE="${TOMCAT_SERVICE:-tomcat10}"
TOMCAT_SERVER_XML="${TOMCAT_SERVER_XML:-/etc/tomcat10/server.xml}"
SYSTEMD_DIR="${SYSTEMD_DIR:-/etc/systemd/system}"
VAULT_FLAG="$TODOPLAN_ETC/vault-managed"
VAULT_APP="todoplan"
VAULT_KEY="DB_PASSWORD"
AGENT_UNIT="openbao-agent-todoplan"

# Vrai si todoPlan est en mode coffre-fort
is_vault_managed() { [ -f "$VAULT_FLAG" ]; }

# Échappement XML d'une valeur placée dans un attribut entre guillemets. La valeur passe par l'entrée standard
# de sed (jamais en argument de commande). L'ordre compte : « & » en premier.
xml_escape()   { printf '%s' "$1" | sed -e 's/&/\&amp;/g' -e 's/</\&lt;/g' -e 's/>/\&gt;/g' -e 's/"/\&quot;/g'; }
xml_unescape() { printf '%s' "$1" | sed -e 's/&quot;/"/g' -e 's/&gt;/>/g' -e 's/&lt;/</g' -e 's/&amp;/\&/g'; }

# Une valeur est « sûre » pour un remplacement sed (délimiteur |, caractères & et \ spéciaux)
safe_value() { [[ "$1" != *'|'* && "$1" != *'&'* && "$1" != *'\'* ]]; }

# Crée le modèle de l'agent à partir du modèle de contexte de todoPlan : UNE seule source de vérité pour le XML.
# Le marqueur de mot de passe devient une expression du coffre, avec échappement XML (un mot de passe contenant
# & < > " resterait valide). Un commentaire signale que le fichier est géré par l'agent.
#   vault_template_from_context MODÈLE_CONTEXTE SORTIE
vault_template_from_context() {
  local tpl expr marker
  tpl="$(<"$1")"
  expr='{{ with secret "secret/data/'"$VAULT_APP"'" }}{{ .Data.data.'"$VAULT_KEY"' | replaceAll "&" "&amp;" | replaceAll "<" "&lt;" | replaceAll ">" "&gt;" | replaceAll "\"" "&quot;" }}{{ end }}'
  marker="<!-- FICHIER GÉRÉ PAR L'AGENT OPENBAO : toute modification manuelle sera écrasée (voir docs/INSTALLATION.md). -->"
  tpl="${tpl//@DB_PASSWORD@/$expr}"
  tpl="${tpl/<Context>/$marker
<Context>}"
  printf '%s\n' "$tpl" > "$2"
}

# Écrit le fichier de contexte Tomcat (sans agent) : le mot de passe est lu sur l'entrée standard, échappé en XML,
# et le fichier est créé en 640 dès le départ.
#   printf '%s\n' "$mdp" | render_context_file MODÈLE DESTINATION
render_context_file() {
  local tpl password
  tpl="$(<"$1")"
  IFS= read -r password
  password="$(xml_escape "$password")"
  ( umask 027; printf '%s\n' "${tpl//@DB_PASSWORD@/$password}" > "$2" )
}

# Remplit le modèle de configuration de l'agent.
#   render_agent_config MODÈLE SORTIE ADRESSE_COFFRE CERTIFICAT DOSSIER_AGENT FICHIER_CONTEXTE GROUPE COMMANDE
render_agent_config() {
  local v
  for v in "$3" "$4" "$5" "$6" "$7" "$8"; do safe_value "$v" || return 1; done
  sed -e "s|@BAO_ADDR@|$3|g" -e "s|@BAO_CACERT@|$4|g" -e "s|@AGENT_DIR@|$5|g" \
      -e "s|@CONTEXT_FILE@|$6|g" -e "s|@TOMCAT_GROUP@|$7|g" -e "s|@RESTART_COMMAND@|$8|g" "$1" > "$2"
}

# Remplit le modèle du service systemd.   render_unit MODÈLE SORTIE DOSSIER_AGENT DOSSIER_DU_CONTEXTE
render_unit() {
  safe_value "$3" && safe_value "$4" || return 1
  sed -e "s|@AGENT_DIR@|$3|g" -e "s|@CONTEXT_DIR@|$4|g" "$1" > "$2"
}

# Port de Tomcat : variable TOMCAT_PORT, sinon lu dans server.xml (connecteur local), sinon 18080
tomcat_port() {
  local p="${TOMCAT_PORT:-}"
  if [ -z "$p" ] && [ -r "$TOMCAT_SERVER_XML" ]; then
    p="$(sed -n 's/.*<Connector port="\([0-9]\{2,5\}\)" address="127\.0\.0\.1".*/\1/p' "$TOMCAT_SERVER_XML" | head -n 1)"
  fi
  printf '%s' "${p:-18080}"
}

# Attend (jusqu'à N secondes) que todoPlan réponde « UP » sur /health
#   wait_todoplan_up PORT SECONDES
wait_todoplan_up() {
  local i
  for ((i = 0; i < ${2:-60}; i++)); do
    if curl -fsS -m 5 "http://127.0.0.1:$1/todoplan/health" 2>/dev/null | grep -q '"UP"'; then return 0; fi
    sleep 1
  done
  return 1
}

# Mot de passe de la base, tel qu'écrit dans le fichier de contexte (désescapé) ; vide si introuvable
password_in_context_file() {
  local raw
  raw="$(sed -n 's/.*password="\([^"]*\)".*/\1/p' "$1" | head -n 1)"
  xml_unescape "$raw"
}
