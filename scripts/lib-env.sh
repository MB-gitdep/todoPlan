#!/usr/bin/env bash
# =============================================================================
# Chargement SÛR d'un fichier .env (utilisé par install.sh ; ce fichier se « source », il ne se lance pas).
#
# Règles de sécurité :
#   - le fichier n'est JAMAIS exécuté (pas de « source ») : une ligne piégée ne peut lancer aucune commande ;
#   - il doit être lisible par son seul propriétaire (droits 600 ou 400) ;
#   - seules les clés connues sont acceptées, avec un format strict pour chaque valeur ;
#   - une variable déjà définie dans l'environnement garde la priorité ;
#   - les valeurs (secrets) ne sont jamais affichées, même dans un message d'erreur.
# =============================================================================

ENV_ALLOWED_KEYS="TOMCAT_PORT DB_PASSWORD"

# Usage : load_env_file /chemin/.env      (retourne 0 si le fichier est absent ou valide, 1 sinon)
load_env_file() {
  local file="$1" mode owner line key value n=0
  [ -f "$file" ] || return 0

  mode="$(stat -c '%a' "$file")"
  owner="$(stat -c '%U' "$file")"
  if [ "$mode" != "600" ] && [ "$mode" != "400" ]; then
    echo "Le fichier $file est lisible par d'autres utilisateurs (droits $mode)." >&2
    echo "Corrigez avec :  chmod 600 $file" >&2
    return 1
  fi
  if [ "$owner" != "root" ] && [ "$owner" != "${SUDO_USER:-root}" ]; then
    echo "Le fichier $file appartient à « $owner » : refus par prudence." >&2
    return 1
  fi

  while IFS= read -r line || [ -n "$line" ]; do
    n=$((n + 1))
    line="${line%$'\r'}"                              # fins de ligne Windows
    case "$line" in ''|'#'*) continue ;; esac
    if ! [[ "$line" =~ ^([A-Z_]+)=(.*)$ ]]; then
      echo "$file, ligne $n : format attendu  CLE=valeur" >&2
      return 1
    fi
    key="${BASH_REMATCH[1]}"
    value="${BASH_REMATCH[2]}"
    case " $ENV_ALLOWED_KEYS " in
      *" $key "*) ;;
      *) echo "$file, ligne $n : réglage inconnu « $key » (acceptés : $ENV_ALLOWED_KEYS)" >&2; return 1 ;;
    esac
    case "$key" in
      TOMCAT_PORT)
        [[ "$value" =~ ^[0-9]{2,5}$ ]] \
          || { echo "$file, ligne $n : TOMCAT_PORT doit être un nombre" >&2; return 1; } ;;
      DB_PASSWORD)
        [[ "$value" =~ ^[A-Za-z0-9]{16,64}$ ]] \
          || { echo "$file, ligne $n : DB_PASSWORD doit faire 16 à 64 lettres ou chiffres (sans caractère spécial)" >&2; return 1; } ;;
    esac
    # Une variable déjà définie dans l'environnement n'est jamais écrasée
    if [ -z "${!key:-}" ]; then
      printf -v "$key" '%s' "$value"
    fi
  done < "$file"
}
