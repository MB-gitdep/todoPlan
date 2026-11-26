#!/usr/bin/env bash
# =============================================================================
# Test d'intégration du mode coffre-fort : lance un VRAI serveur OpenBao temporaire (le coffre réel n'est pas touché),
# simule une installation todoPlan existante (faux Tomcat, faux systemctl qui lance réellement l'agent OpenBao) et
# fait tourner scripts/vault-enable.sh et scripts/vault-disable.sh.
#
# Prérequis : root, les commandes bao, jq, curl, openssl, python3, et le projet « openbao-debian » :
#   sudo ./tests/vault-integration.sh /chemin/openbao-debian
# =============================================================================
set -u
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
TOOLS="${1:-${OPENBAO_DEBIAN_DIR:-$ROOT/../openbao-debian}}"
[ "$(id -u)" -eq 0 ] || { echo "à lancer en root" >&2; exit 1; }
[ -x "$TOOLS/scripts/init.sh" ] || { echo "projet openbao-debian introuvable : $0 /chemin/openbao-debian" >&2; exit 1; }
for c in bao jq curl openssl python3 getent; do command -v "$c" >/dev/null || { echo "commande manquante : $c" >&2; exit 1; }; done
TOOLS="$(cd "$TOOLS" && pwd)"

W="$(mktemp -d)"
REAL_BAO="$(command -v bao)"; REAL_CURL="$(command -v curl)"; REAL_JQ="$(command -v jq)"; REAL_OPENSSL="$(command -v openssl)"; REAL_SED="$(command -v sed)"; REAL_SHRED="$(command -v shred)"
PIDS=()
cleanup() { for p in "${PIDS[@]}"; do kill "$p" 2>/dev/null; done; sleep 1; rm -rf "$W"; }
trap cleanup EXIT
PASS=0; FAIL=0
check() { local d="$1"; shift; if "$@" >/dev/null 2>&1; then PASS=$((PASS+1)); printf '  OK    %s\n' "$d"; else FAIL=$((FAIL+1)); printf '  ÉCHEC %s\n' "$d"; fi; }
refuse() { local d="$1"; shift; if "$@" >/dev/null 2>&1; then FAIL=$((FAIL+1)); printf '  ÉCHEC %s (accepté à tort)\n' "$d"; else PASS=$((PASS+1)); printf '  OK    %s\n' "$d"; fi; }
section() { printf '\n== %s\n' "$*"; }

export TODOPLAN_ETC="$W/etc-todoplan" TOMCAT_CONTEXT_FILE="$W/tomcat/todoplan.xml" TOMCAT_GROUP=nogroup TOMCAT_SERVICE=tomcat10 \
       TOMCAT_SERVER_XML="$W/server.xml" SYSTEMD_DIR="$W/systemd" OPENBAO_ETC="$W/etc" OPENBAO_AGENT_ETC="$W/agent" \
       OPENBAO_BACKUP_DIR="$W/backups" BAO_ADDR="https://127.0.0.1:18800" BAO_CACERT="$W/etc/tls/tls.crt" OPENBAO_ADMIN_USER=admin
unset BAO_TOKEN TOMCAT_PORT
getent group nogroup >/dev/null || { echo "groupe « nogroup » absent : adaptez TOMCAT_GROUP dans ce test" >&2; exit 1; }
# shellcheck source=../scripts/lib-vault.sh
. "$ROOT/scripts/lib-vault.sh"
# shellcheck source=/dev/null
. "$TOOLS/scripts/lib.sh"
# shellcheck source=/dev/null
. "$TOOLS/scripts/lib-install.sh"
TEMPLATE="$ROOT/deploy/todoplan-context.xml.template"

section "Fonctions : échappement XML, modèle de l'agent, valeurs sûres, port"
SPECIAL='p&ss<w>"o'"'"'rd-XYZ'
check "échappement puis désescapement : valeur identique" test "$(xml_unescape "$(xml_escape "$SPECIAL")")" = "$SPECIAL"
check "échappement : & < > \" convertis" test "$(xml_escape 'a&b<c>d"e')" = 'a&amp;b&lt;c&gt;d&quot;e'
check "un texte déjà échappé est échappé une seule fois par passage (& d'abord)" test "$(xml_escape '&amp;')" = '&amp;amp;'
vault_template_from_context "$TEMPLATE" "$W/t.ctmpl"
check "modèle de l'agent : expression du coffre avec échappement XML" bash -c "grep -q 'secret \"secret/data/todoplan\"' '$W/t.ctmpl' && grep -q 'replaceAll \"&\" \"&amp;\"' '$W/t.ctmpl'"
check "modèle de l'agent : commentaire « géré par l'agent » avant <Context>" bash -c "grep -q 'AGENT OPENBAO' '$W/t.ctmpl' && [ \$(grep -n 'AGENT OPENBAO' '$W/t.ctmpl' | cut -d: -f1) -lt \$(grep -n '^<Context>' '$W/t.ctmpl' | cut -d: -f1) ]"
check "modèle de l'agent : le marqueur d'origine a disparu" bash -c "! grep -q '@DB_PASSWORD@' '$W/t.ctmpl'"
check "modèle de l'agent : le reste du XML est conservé (Resource, Valve)" bash -c "grep -q 'jdbc/todoplan' '$W/t.ctmpl' && grep -q 'RemoteIpValve' '$W/t.ctmpl'"
check "valeur sûre refusée si elle contient | ou &" bash -c ". '$ROOT/scripts/lib-vault.sh'; ! safe_value 'a|b' && ! safe_value 'a&b' && safe_value '/etc/x'"
printf '    <Connector port="18999" address="127.0.0.1" protocol="HTTP/1.1"\n' > "$W/server.xml"
check "port de Tomcat lu dans server.xml" test "$(tomcat_port)" = "18999"

section "Démarrage d'un vrai coffre OpenBao temporaire et d'un faux Tomcat"
mkdir -p "$W/etc/tls" "$W/data/raft" "$W/log" "$W/tomcat" "$W/systemd" "$W/shim"
render_config "$TOOLS/config/openbao.hcl.template" "$W/etc/openbao.hcl" 18800 18801 test "$W/data" "$W/etc/tls" "$W/log"
generate_tls "$W/etc/tls" "$(hostname)"
nohup "$REAL_BAO" server -config="$W/etc/openbao.hcl" > "$W/server.log" 2>&1 < /dev/null & PIDS+=($!)
cat > "$W/health.py" <<'PY'
import http.server, socketserver
class H(http.server.BaseHTTPRequestHandler):
    def do_GET(self):
        if self.path == "/todoplan/health":
            body = b'{"status":"UP"}'
            self.send_response(200); self.send_header("Content-Length", str(len(body))); self.end_headers(); self.wfile.write(body)
        else:
            self.send_response(404); self.end_headers()
    def log_message(self, *a): pass
socketserver.TCPServer.allow_reuse_address = True
socketserver.TCPServer(("127.0.0.1", 18999), H).serve_forever()
PY
nohup python3 "$W/health.py" > /dev/null 2>&1 < /dev/null & PIDS+=($!)
for _ in $(seq 1 30); do sleep 0.5; "$REAL_CURL" -s -o /dev/null --cacert "$BAO_CACERT" "$BAO_ADDR/v1/sys/health" && break; done
ADMIN_PW="Admin-Passw0rd-Tres-Long!"
printf 'oui\nadmin\n%s\n%s\nj'"'"'ai sauvegardé les parts\n%s\n' "$ADMIN_PW" "$ADMIN_PW" "$ADMIN_PW" | "$TOOLS/scripts/init.sh" > "$W/init.out" 2>&1
check "coffre initialisé et déverrouillé" test "$(seal_state)" = "unsealed"
check "faux Tomcat : /todoplan/health répond UP" wait_todoplan_up 18999 10

# --- Mouchards d'arguments et faux systemctl (qui lance VRAIMENT l'agent OpenBao) ---
for pair in "bao:$REAL_BAO" "curl:$REAL_CURL" "jq:$REAL_JQ" "openssl:$REAL_OPENSSL" "sed:$REAL_SED" "shred:$REAL_SHRED"; do
  n="${pair%%:*}"; r="${pair#*:}"
  printf '#!/bin/bash\nprintf "%%s %%s\\n" "%s" "$*" >> "%s/argv.log"\nexec "%s" "$@"\n' "$n" "$W" "$r" > "$W/shim/$n"; chmod +x "$W/shim/$n"
done
cat > "$W/shim/systemctl" <<SH
#!/bin/bash
echo "\$*" >> "$W/systemctl.log"
case "\$*" in
  "enable --now openbao-agent-todoplan")
    [ "\${FAIL_AGENT:-0}" = 1 ] && exit 1
    { echo 'exit_after_auth = true'; cat "$W/agent/todoplan/agent.hcl"; } > "$W/agent-once.hcl"
    PATH="$W/shim:\$PATH" timeout 60 "$REAL_BAO" agent -config="$W/agent-once.hcl" >> "$W/agent.log" 2>&1
    exit \$? ;;
esac
exit 0
SH
chmod +x "$W/shim/systemctl"
run() { PATH="$W/shim:$PATH" "$@"; }
valid_xml() { python3 -c "import xml.dom.minidom as m; m.parse('$1')"; }
ctx_password() { python3 -c "import xml.dom.minidom as m; print(m.parse('$1').getElementsByTagName('Resource')[0].getAttribute('password'), end='')"; }
login() { printf '%s' "$ADMIN_PW" | login_userpass admin; }

# --- Installation todoPlan « existante » : mot de passe + fichier de contexte, comme install.sh les crée ---
install -d -m 700 "$TODOPLAN_ETC"
OLD_PW="$(openssl rand -base64 48 | tr -dc 'A-Za-z0-9' | head -c 32)"
( umask 077; printf '%s' "$OLD_PW" > "$TODOPLAN_ETC/db.password" )
printf '%s\n' "$OLD_PW" | render_context_file "$TEMPLATE" "$TOMCAT_CONTEXT_FILE"
chown "root:nogroup" "$TOMCAT_CONTEXT_FILE"; chmod 640 "$TOMCAT_CONTEXT_FILE"
cp -p "$TOMCAT_CONTEXT_FILE" "$W/contexte-origine.xml"
check "fichier de contexte d'origine valide et sans marqueur d'agent" bash -c "python3 -c \"import xml.dom.minidom as m; m.parse('$TOMCAT_CONTEXT_FILE')\" && ! grep -q 'AGENT OPENBAO' '$TOMCAT_CONTEXT_FILE'"

section "vault-enable.sh : activation du mode coffre-fort"
printf '%s\n' "$ADMIN_PW" | run "$ROOT/scripts/vault-enable.sh" --tools "$TOOLS" --delete-old-password > "$W/enable.out" 2>&1; RC=$?
check "vault-enable.sh réussit" test "$RC" -eq 0
TOKEN="$(login)"
check "le mot de passe de la base est dans le coffre" test "$(BAO_TOKEN="$TOKEN" "$REAL_BAO" kv get -mount=secret -field=DB_PASSWORD todoplan 2>/dev/null)" = "$OLD_PW"
check "identifiants de l'agent en 600 dans un dossier 700" bash -c "[ \"\$(stat -c %a '$W/agent/todoplan/secret_id')\" = 600 ] && [ \"\$(stat -c %a '$W/agent/todoplan/role_id')\" = 600 ] && [ \"\$(stat -c %a '$W/agent/todoplan')\" = 700 ]"
check "configuration de l'agent : aucun secret dedans" bash -c "! grep -qF -e '$OLD_PW' -e \"\$(cat '$W/agent/todoplan/secret_id')\" '$W/agent/todoplan/agent.hcl'"
check "configuration de l'agent : groupe, droits, commande de redémarrage" bash -c "grep -q 'group *= \"nogroup\"' '$W/agent/todoplan/agent.hcl' && grep -q 'perms *= \"0640\"' '$W/agent/todoplan/agent.hcl' && grep -q 'systemctl restart tomcat10' '$W/agent/todoplan/agent.hcl'"
check "service systemd installé avec le bon dossier en écriture" bash -c "grep -q 'ReadWritePaths=$W/tomcat' '$W/systemd/openbao-agent-todoplan.service' && grep -q 'ConditionPathExists=$W/agent/todoplan/agent.hcl' '$W/systemd/openbao-agent-todoplan.service'"
check "fichier de contexte réécrit PAR L'AGENT (commentaire présent)" grep -q "AGENT OPENBAO" "$TOMCAT_CONTEXT_FILE"
check "fichier de contexte : droits 640, groupe de Tomcat" test "$(stat -c '%a %G' "$TOMCAT_CONTEXT_FILE")" = "640 nogroup"
check "fichier de contexte : XML valide" valid_xml "$TOMCAT_CONTEXT_FILE"
check "fichier de contexte : même mot de passe qu'avant" test "$(ctx_password "$TOMCAT_CONTEXT_FILE")" = "$OLD_PW"
check "systemctl : daemon-reload, démarrage de l'agent, redémarrage de Tomcat par l'agent" bash -c "grep -q '^daemon-reload' '$W/systemctl.log' && grep -q '^enable --now openbao-agent-todoplan' '$W/systemctl.log' && grep -q '^restart tomcat10' '$W/systemctl.log'"
check "fichier-témoin du mode coffre-fort créé" test -f "$TODOPLAN_ETC/vault-managed"
check "is_vault_managed vrai" is_vault_managed
check "sauvegarde temporaire de l'ancien fichier effacée" test ! -e "$TODOPLAN_ETC/todoplan.xml.avant-vault"
check "ancien fichier du mot de passe effacé (--delete-old-password)" test ! -e "$TODOPLAN_ETC/db.password"
printf '%s\n' "$ADMIN_PW" | run "$ROOT/scripts/vault-enable.sh" --tools "$TOOLS" > "$W/enable2.out" 2>&1; RC2=$?
check "une 2e activation est refusée (déjà activé)" bash -c "[ $RC2 -ne 0 ] && grep -q 'déjà activé' '$W/enable2.out'"

section "Mot de passe avec caractères spéciaux (& < > \" ') : le XML reste valide"
{ printf '%s\n' "$ADMIN_PW"; printf '%s' "$SPECIAL"; } | run "$TOOLS/scripts/secret-set.sh" todoplan DB_PASSWORD >/dev/null 2>&1
: > "$W/systemctl.log"
{ echo 'exit_after_auth = true'; cat "$W/agent/todoplan/agent.hcl"; } > "$W/agent-once.hcl"
PATH="$W/shim:$PATH" timeout 60 "$REAL_BAO" agent -config="$W/agent-once.hcl" >> "$W/agent.log" 2>&1
check "le fichier généré reste un XML valide" valid_xml "$TOMCAT_CONTEXT_FILE"
check "la valeur relue par un analyseur XML est exactement le mot de passe d'origine" test "$(ctx_password "$TOMCAT_CONTEXT_FILE")" = "$SPECIAL"
check "le changement de mot de passe a redémarré Tomcat" grep -q "^restart tomcat10" "$W/systemctl.log"
check "droits conservés après réécriture (640, groupe de Tomcat)" test "$(stat -c '%a %G' "$TOMCAT_CONTEXT_FILE")" = "640 nogroup"

section "vault-disable.sh : retour au mode normal"
: > "$W/systemctl.log"
printf '%s\n' "$ADMIN_PW" | run "$ROOT/scripts/vault-disable.sh" --tools "$TOOLS" > "$W/disable.out" 2>&1; RC=$?
check "vault-disable.sh réussit" test "$RC" -eq 0
check "mot de passe rétabli dans /etc/todoplan/db.password (600)" bash -c '[ "$(cat "$1")" = "$2" ] && [ "$(stat -c %a "$1")" = 600 ]' _ "$TODOPLAN_ETC/db.password" "$SPECIAL"
check "fichier de contexte réécrit sans agent : XML valide, bon mot de passe" bash -c "python3 -c \"import xml.dom.minidom as m; m.parse('$TOMCAT_CONTEXT_FILE')\" && ! grep -q 'AGENT OPENBAO' '$TOMCAT_CONTEXT_FILE'"
check "…avec le mot de passe spécial correctement échappé" test "$(ctx_password "$TOMCAT_CONTEXT_FILE")" = "$SPECIAL"
check "…droits 640, groupe de Tomcat" test "$(stat -c '%a %G' "$TOMCAT_CONTEXT_FILE")" = "640 nogroup"
check "service de l'agent supprimé et arrêté" bash -c "[ ! -e '$W/systemd/openbao-agent-todoplan.service' ] && grep -q '^disable --now openbao-agent-todoplan' '$W/systemctl.log'"
check "Tomcat redémarré" grep -q "^restart tomcat10" "$W/systemctl.log"
check "fichier-témoin supprimé" test ! -e "$TODOPLAN_ETC/vault-managed"
check "avertissement sur les caractères spéciaux (install.sh ne les gère pas)" grep -q "caractères spéciaux" "$W/disable.out"
check "le secret reste dans le coffre" test "$(BAO_TOKEN="$(login)" "$REAL_BAO" kv get -mount=secret -field=DB_PASSWORD todoplan 2>/dev/null)" = "$SPECIAL"
refuse "vault-disable.sh refusé quand le mode n'est pas activé" bash -c "printf '%s\n' '$ADMIN_PW' | PATH='$W/shim:$PATH' '$ROOT/scripts/vault-disable.sh' --tools '$TOOLS'"

section "Échec simulé de l'agent : RETOUR EN ARRIÈRE automatique"
cp -p "$TOMCAT_CONTEXT_FILE" "$W/contexte-avant-echec.xml"
: > "$W/systemctl.log"
printf '%s\n' "$ADMIN_PW" | FAIL_AGENT=1 run "$ROOT/scripts/vault-enable.sh" --tools "$TOOLS" > "$W/enable-fail.out" 2>&1; RCF=$?
check "vault-enable.sh échoue (code non nul)" test "$RCF" -ne 0
check "message : todoPlan remis dans son état d'origine" grep -q "remis dans son état d'origine" "$W/enable-fail.out"
check "l'ancien fichier de contexte est restauré à l'identique" cmp -s "$TOMCAT_CONTEXT_FILE" "$W/contexte-avant-echec.xml"
check "droits restaurés (640, groupe de Tomcat)" test "$(stat -c '%a %G' "$TOMCAT_CONTEXT_FILE")" = "640 nogroup"
check "service de l'agent supprimé" test ! -e "$W/systemd/openbao-agent-todoplan.service"
check "mode coffre-fort NON activé (pas de fichier-témoin)" test ! -e "$TODOPLAN_ETC/vault-managed"
check "Tomcat redémarré par le retour en arrière" grep -q "^restart tomcat10" "$W/systemctl.log"
check "sauvegarde temporaire effacée" test ! -e "$TODOPLAN_ETC/todoplan.xml.avant-vault"
check "ancien fichier de mot de passe conservé (rien perdu)" test -s "$TODOPLAN_ETC/db.password"

section "install.sh : prise en compte du mode coffre-fort (contrôle statique)"
check "install.sh charge lib-vault.sh et détecte le mode" grep -q 'is_vault_managed' "$ROOT/scripts/install.sh"
check "install.sh : 3 branches « mode coffre-fort » (mot de passe, rôle SQL, fichier de contexte)" test "$(grep -c 'VAULT_MANAGED" -eq 1' "$ROOT/scripts/install.sh")" -eq 3
check "install.sh : en mode coffre-fort, aucun ALTER ROLE ni CREATE ROLE dans la branche gérée" bash -c "awk '/VAULT_MANAGED\" -eq 1 \]; then/{f=1} /^else\$/{f=0} f' '$ROOT/scripts/install.sh' | grep -c -E 'ALTER ROLE|CREATE ROLE' | grep -q '^0\$'"

section "SÉCURITÉ : aucun secret dans les arguments de commandes (ce que « ps » montrerait)"
SID="$(<"$W/agent/todoplan/secret_id")"
check "le journal des arguments contient bien les commandes lancées" bash -c "[ \$(wc -l < '$W/argv.log') -gt 50 ] && grep -q '^bao ' '$W/argv.log' && grep -q '^sed ' '$W/argv.log'"
for pair in "mot de passe de la base:$OLD_PW" "mot de passe spécial:$SPECIAL" "mot de passe administrateur:$ADMIN_PW" "secret_id de l'agent:$SID"; do
  label="${pair%%:*}"; val="${pair#*:}"
  check "$label : absent des arguments" bash -c "! grep -qF -- \"\$1\" '$W/argv.log'" _ "$val"
done
check "les parts de clé ne sont pas dans les journaux ni les fichiers de l'agent" bash -c "! grep -rqF \"\$(sed -n 's/^Part 1 sur 5 : //p' '$W/init.out')\" '$W/agent' '$W/etc-todoplan' '$W/argv.log' '$W/systemctl.log'"

printf '\n==============================\nRésultat : %d réussis, %d échec(s)\n' "$PASS" "$FAIL"
[ "$FAIL" -eq 0 ]
