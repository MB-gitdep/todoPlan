#!/usr/bin/env bash
# =============================================================================
# Relie ce dossier à un dépôt GitHub et y envoie le code, l'historique et les versions (tags).
#
# Avant de lancer ce script, créez sur github.com un dépôt VIDE : sans README, sans .gitignore, sans licence
# (ces fichiers existent déjà ici ; s'ils existaient aussi sur GitHub, l'envoi serait refusé).
#
# Usage :
#   ./scripts/github-setup.sh https://github.com/VOTRE-NOM/todoplan.git
#   ./scripts/github-setup.sh git@github.com:VOTRE-NOM/todoplan.git
#   ./scripts/github-setup.sh <adresse> --rewrite-author     (remplace l'identité provisoire des anciens commits)
#
# Le script est relançable : il met simplement l'adresse à jour et renvoie les nouveautés.
# =============================================================================
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"

URL="${1:-}"
REWRITE=0
[ "${2:-}" = "--rewrite-author" ] && REWRITE=1

if [ -z "$URL" ]; then
  sed -n '2,15p' "${BASH_SOURCE[0]}" | sed 's/^# \{0,1\}//'
  exit 1
fi
if ! [[ "$URL" =~ ^(https://github\.com/|git@github\.com:)[^/[:space:]]+/[^/[:space:]]+$ ]]; then
  echo "Attention : cette adresse ne ressemble pas à une adresse GitHub (https://github.com/NOM/DEPOT.git)."
fi

command -v git >/dev/null 2>&1 || { echo "git n'est pas installé : sudo apt install git" >&2; exit 1; }

# 1. Dépôt git : si le dossier vient d'une archive sans historique, on en crée un
if ! git rev-parse --is-inside-work-tree >/dev/null 2>&1; then
  echo "==> Création du dépôt git local"
  git init -q -b main
fi

# 2. Identité des commits (nom et adresse e-mail affichés sur GitHub)
NAME="$(git config user.name || true)"
EMAIL="$(git config user.email || true)"
if [ -z "$NAME" ]; then
  read -rp "Votre nom (affiché sur GitHub) : " NAME
  git config user.name "$NAME"
fi
if [ -z "$EMAIL" ]; then
  echo "Astuce : pour ne pas montrer votre vraie adresse, utilisez celle de GitHub (Settings > Emails > « Keep my email address private »)."
  read -rp "Votre adresse e-mail : " EMAIL
  git config user.email "$EMAIL"
fi
echo "==> Identité utilisée : $NAME <$EMAIL>"

# 3. Premier commit si le dépôt est neuf
if ! git rev-parse HEAD >/dev/null 2>&1; then
  git add -A
  git commit -q -m "Version initiale"
fi

# 4. Remplacement de l'identité des anciens commits (facultatif)
if [ "$REWRITE" -eq 1 ]; then
  if [ -n "$(git status --porcelain)" ]; then
    echo "Des modifications ne sont pas encore enregistrées dans git. Enregistrez-les d'abord :" >&2
    echo "  git add -A && git commit -m \"Description de la modification\"" >&2
    exit 1
  fi
  echo
  echo "ATTENTION : l'historique va être réécrit. Tous les commits et toutes les versions (tags) seront signés"
  echo "« $NAME <$EMAIL> ». À faire UNE SEULE FOIS, avant le premier envoi sur GitHub."
  read -rp "Tapez oui pour continuer : " CONFIRM
  [ "$CONFIRM" = "oui" ] || { echo "Abandon."; exit 1; }
  export NEW_NAME="$NAME" NEW_EMAIL="$EMAIL" FILTER_BRANCH_SQUELCH_WARNING=1
  git filter-branch -f --env-filter '
    export GIT_AUTHOR_NAME="$NEW_NAME"    GIT_AUTHOR_EMAIL="$NEW_EMAIL"
    export GIT_COMMITTER_NAME="$NEW_NAME" GIT_COMMITTER_EMAIL="$NEW_EMAIL"
  ' --tag-name-filter cat -- --branches --tags >/dev/null
  # Supprime la sauvegarde automatique de l'ancien historique (sinon l'ancienne identité resterait dans le dossier)
  git for-each-ref --format='%(refname)' refs/original/ | xargs -r -n1 git update-ref -d
  git reflog expire --expire=now --all
  git gc -q --prune=now
  echo "==> Historique réécrit."
fi

# 4 bis. Protection contre les fuites de secrets : active le hook de contrôle avant chaque commit, puis
# examine TOUT l'historique avant le premier envoi. Un secret envoyé sur GitHub doit être considéré comme public.
git config core.hooksPath .githooks
echo "==> Recherche de secrets dans tout l'historique"
if ! "$ROOT/scripts/check-secrets.sh" --history; then
  echo "Envoi annulé : corrigez d'abord les points signalés ci-dessus." >&2
  exit 1
fi

# 5. Adresse du dépôt distant (« origin »)
if git remote get-url origin >/dev/null 2>&1; then
  git remote set-url origin "$URL"
else
  git remote add origin "$URL"
fi
git branch -M main

# 6. Envoi du code, puis des versions
echo "==> Envoi vers $URL"
if ! { git push -u origin main && git push origin --tags; }; then
  cat >&2 <<'MSG'

L'envoi a échoué. Causes fréquentes :
  - Le dépôt GitHub n'est pas vide (il contient un README ou une licence créés automatiquement) :
    recréez-le en laissant ces cases décochées.
  - Authentification en HTTPS : GitHub n'accepte plus le mot de passe du compte. Utilisez un « jeton d'accès
    personnel » (GitHub > Settings > Developer settings > Personal access tokens) à la place du mot de passe.
  - Authentification en SSH : ajoutez votre clé publique dans GitHub > Settings > SSH and GPG keys.
MSG
  exit 1
fi

echo
echo "Terminé : le projet est en ligne. Pour envoyer les prochaines modifications :"
echo "  git add -A && git commit -m \"Description de la modification\" && git push"
