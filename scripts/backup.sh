#!/usr/bin/env bash
# =============================================================================
# Sauvegarde la base todoPlan dans un fichier compressé, lisible par root SEUL.
#
# Usage :   sudo ./scripts/backup.sh [dossier]          (par défaut : /var/backups/todoplan)
# Les 14 sauvegardes les plus récentes sont gardées (changer avec KEEP=30 sudo ./scripts/backup.sh).
#
# Pourquoi un script : une sauvegarde contient les empreintes de TOUS les mots de passe. Créée à la main avec
# « pg_dump > fichier », elle serait lisible par tous les utilisateurs du serveur. Ici le dossier est en 700
# et chaque fichier en 600.
#
# Sauvegarde automatique chaque nuit à 3 h (ligne à ajouter avec « sudo crontab -e ») :
#   0 3 * * * /chemin/vers/todoplan/scripts/backup.sh
# Pensez à copier ces fichiers sur une AUTRE machine : une sauvegarde sur le même disque ne protège pas d'une panne.
# =============================================================================
set -euo pipefail

if [ "$(id -u)" -ne 0 ]; then
  echo "Ce script doit être lancé en root : sudo $0" >&2
  exit 1
fi

DIR="${1:-/var/backups/todoplan}"
KEEP="${KEEP:-14}"
[[ "$KEEP" =~ ^[0-9]+$ ]] && [ "$KEEP" -ge 1 ] || { echo "KEEP doit être un nombre supérieur à 0." >&2; exit 1; }

umask 077
install -d -m 700 "$DIR"
FILE="$DIR/todoplan-$(date +%F-%H%M%S).sql.gz"

# Si pg_dump échoue, « pipefail » arrête le script : on supprime alors le fichier incomplet
if ! runuser -u postgres -- pg_dump todoplan | gzip > "$FILE"; then
  rm -f "$FILE"
  echo "La sauvegarde a échoué (la base todoplan est-elle accessible ?)." >&2
  exit 1
fi
chmod 600 "$FILE"

# Suppression des sauvegardes les plus anciennes
ls -1t "$DIR"/todoplan-*.sql.gz | tail -n +"$((KEEP + 1))" | xargs -r rm -f --

echo "Sauvegarde créée : $FILE ($(du -h "$FILE" | cut -f1))"
