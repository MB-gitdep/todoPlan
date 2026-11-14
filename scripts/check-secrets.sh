#!/usr/bin/env bash
# =============================================================================
# Cherche des SECRETS (mots de passe, clés, jetons, sauvegardes) dans git, avant qu'ils ne partent sur GitHub.
#
# Usage :
#   ./scripts/check-secrets.sh            les modifications en attente de commit (utilisé par le hook pre-commit)
#   ./scripts/check-secrets.sh --all      tous les fichiers suivis par git
#   ./scripts/check-secrets.sh --history  tout l'historique (tous les commits, toutes les branches)
#
# Ce que le script cherche :
#   - des fichiers qui ne doivent jamais être suivis : .env, clés privées (.pem, .key...), mots de passe, sauvegardes ;
#   - dans le texte : clés privées, jetons GitHub, clés AWS, jetons Slack, mots de passe écrits en clair,
#     identifiants dans une adresse (https://utilisateur:motdepasse@serveur).  secret-scan: ignore
# Il n'affiche JAMAIS la valeur trouvée : seulement le fichier, la ligne et la règle.
# Pour ignorer une ligne volontaire (exemple de documentation), écrire « secret-scan: ignore » sur cette ligne.
#
# Code de sortie : 0 = rien trouvé, 1 = secret probable trouvé, 2 = mauvaise utilisation.
# =============================================================================
set -uo pipefail

command -v git >/dev/null 2>&1 || { echo "git n'est pas installé." >&2; exit 2; }
cd "$(git rev-parse --show-toplevel 2>/dev/null)" || { echo "Ce dossier n'est pas un dépôt git." >&2; exit 2; }

MODE="${1:---staged}"
case "$MODE" in
  --staged|staged|--all|all|--history|history) ;;
  *) sed -n '2,19p' "${BASH_SOURCE[0]}" | sed 's/^# \{0,1\}//'; exit 2 ;;
esac

TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
FOUND=0

# ---- 1. Noms de fichiers interdits ------------------------------------------------------------
FORBIDDEN_NAMES='(^|/)\.env($|\.[^/]*$)|\.password$|\.(pem|key|p12|pfx|jks|keystore)$|(^|/)id_(rsa|dsa|ecdsa|ed25519)|\.sql\.gz$|\.dump$|(^|/)todoplan\.xml$'
case "$MODE" in
  --staged|staged)   git diff --cached --name-only --diff-filter=ACMR ;;
  --all|all)         git ls-files ;;
  --history|history) git log --all --name-only --format= | sort -u ;;
esac > "$TMP/names"
grep -E "$FORBIDDEN_NAMES" "$TMP/names" | grep -vE '(^|/)\.env\.example$' > "$TMP/bad_names" || true
if [ -s "$TMP/bad_names" ]; then
  FOUND=1
  echo "FICHIERS INTERDITS (ils contiennent ou peuvent contenir des secrets) :" >&2
  sed 's/^/  - /' "$TMP/bad_names" >&2
fi

# ---- 2. Contenu : flux de lignes « emplacement<TAB>texte » ---------------------------------------
AWK_DIFF='
  /^@@commit /          { commit = $2; next }
  /^\+\+\+ b\//         { file = substr($0, 7); next }
  /^@@ -/               { match($0, /\+[0-9]+/); line = substr($0, RSTART + 1, RLENGTH - 1) + 0; next }
  /^\+/ && !/^\+\+\+/   { loc = (commit != "" ? commit ":" : "") file ":" line; printf "%s\t%s\n", loc, substr($0, 2); line++ }
'
case "$MODE" in
  --staged|staged)   git diff --cached -U0 --no-color --diff-filter=ACMR | awk "$AWK_DIFF" ;;
  --history|history) git log --all -p -U0 --no-color --format='@@commit %h' | awk "$AWK_DIFF" ;;
  --all|all)         git grep -I -n -e '' | sed -E 's/^([^:]+:[0-9]+):/\1\t/' ;;
esac | grep -v 'secret-scan: ignore' > "$TMP/stream" || true

# Règles : « nom@@expression régulière étendue » (grep -E, sans tenir compte de la casse)
RULES=(
  "clé privée@@-----BEGIN ([A-Z]+ )*PRIVATE KEY-----"
  "jeton GitHub@@(ghp|gho|ghu|ghs|ghr)_[A-Za-z0-9]{36}|github_pat_[A-Za-z0-9_]{40,}"
  "clé AWS@@AKIA[0-9A-Z]{16}"
  "jeton Slack@@xox[baprs]-[A-Za-z0-9-]{10,}"
  "mot de passe ou secret en clair@@[A-Za-z0-9_]*(password|passwd|pwd|secret|token|api[_-]?key)[\"']?[[:space:]]*[:=][[:space:]]*[\"'][^\"'\$@{}[:space:]]{8,}[\"']"
  "identifiants dans une adresse@@://[^/[:space:]:@]+:[^/[:space:]@]+@"
)
for rule in "${RULES[@]}"; do
  name="${rule%%@@*}"
  regex="${rule#*@@}"
  if grep -iE -e "$regex" "$TMP/stream" | cut -f1 > "$TMP/hits" && [ -s "$TMP/hits" ]; then
    FOUND=1
    echo "SECRET PROBABLE : $name" >&2
    sed 's/^/  - /' "$TMP/hits" >&2
  fi
done

# ---- 3. Résultat --------------------------------------------------------------------------------
if [ "$FOUND" -eq 1 ]; then
  cat >&2 <<'MSG'

Rien n'a été validé. Pour corriger :
  - Un fichier interdit : le retirer de git (« git rm --cached FICHIER ») et vérifier qu'il figure dans .gitignore.
  - Un secret dans le texte : le retirer du fichier et le placer dans le fichier .env (ignoré par git).
  - Un secret déjà présent dans l'historique ou déjà envoyé sur GitHub : le considérer comme PUBLIC.
    Changez-le immédiatement (nouveau mot de passe, jeton révoqué), puis nettoyez l'historique.
  - Fausse alerte (exemple de documentation) : ajouter « secret-scan: ignore » sur la ligne concernée.
MSG
  exit 1
fi
echo "Aucun secret trouvé ($MODE)."
