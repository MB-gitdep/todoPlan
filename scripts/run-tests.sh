#!/usr/bin/env bash
# =============================================================================
# Lance les tests unitaires de todoPlan. Aucun droit root nécessaire, aucune base de données.
#
# Usage :
#   ./scripts/run-tests.sh                        tous les tests
#   ./scripts/run-tests.sh ValidationTest         une classe de test
#   ./scripts/run-tests.sh ValidationTest#titleIsTrimmed    une seule méthode
#   ./scripts/run-tests.sh --offline [...]        force le mode sans Maven (voir ci-dessous)
#
# Deux modes :
#   - Maven (par défaut s'il est installé) : même commande que le build officiel (mvn test) ;
#   - hors ligne (si Maven est absent, ou avec --offline) : compile et lance les tests avec javac
#     et JUnit fournis par Debian, sans rien télécharger.
#     Paquets nécessaires : sudo apt install default-jdk-headless junit5 libtomcat10-java
#
# Code de sortie : 0 si tous les tests passent, différent de 0 sinon (utilisable dans un script ou une CI).
# =============================================================================
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"

OFFLINE=0
if [ "${1:-}" = "--offline" ]; then
  OFFLINE=1
  shift
fi
TARGET="${1:-}"   # vide, "Classe" ou "Classe#methode"

# --- Mode Maven ---------------------------------------------------------------
if [ "$OFFLINE" -eq 0 ] && command -v mvn >/dev/null 2>&1; then
  echo "==> Tests avec Maven"
  if [ -n "$TARGET" ]; then
    exec mvn -B test -Dtest="$TARGET"
  fi
  exec mvn -B test
fi

# --- Mode hors ligne (javac + JUnit Console) -------------------------------------
JARS=/usr/share/java
SERVLET_API="$JARS/tomcat10-servlet-api.jar"
JUNIT_API="$JARS/junit-jupiter-api.jar"
JUNIT_COMMONS="$JARS/junit-platform-commons.jar"
OPENTEST="$JARS/opentest4j.jar"
APIGUARDIAN="$JARS/apiguardian-api.jar"
JUNIT_CONSOLE="$JARS/junit-platform-console-standalone.jar"

for f in "$SERVLET_API" "$JUNIT_API" "$JUNIT_COMMONS" "$OPENTEST" "$APIGUARDIAN" "$JUNIT_CONSOLE"; do
  if [ ! -f "$f" ]; then
    echo "Fichier manquant : $f" >&2
    echo "Installez les dépendances :  sudo apt install default-jdk-headless junit5 libtomcat10-java" >&2
    echo "(ou installez Maven : sudo apt install maven)" >&2
    exit 1
  fi
done
command -v javac >/dev/null 2>&1 || { echo "javac introuvable : sudo apt install default-jdk-headless" >&2; exit 1; }

echo "==> Tests hors ligne (javac + JUnit)"
WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT       # nettoyage automatique, même en cas d'erreur
mkdir -p "$WORK/main" "$WORK/test"

# 1. Compilation du code de l'application
# shellcheck disable=SC2046  # liste de fichiers sans espace : le découpage en mots est voulu
javac -encoding UTF-8 --release 17 -cp "$SERVLET_API" -d "$WORK/main" \
  $(find src/main/java -name '*.java')

# 2. Compilation des tests
TEST_CP="$WORK/main:$SERVLET_API:$JUNIT_API:$JUNIT_COMMONS:$OPENTEST:$APIGUARDIAN"
# shellcheck disable=SC2046
javac -encoding UTF-8 --release 17 -cp "$TEST_CP" -d "$WORK/test" \
  $(find src/test/java -name '*.java')

# 3. Sélection : tout, une classe ou une méthode
RUN_CP="$WORK/main:$WORK/test:$SERVLET_API"
if [ -z "$TARGET" ]; then
  SELECT=(--scan-classpath "$WORK/test")
else
  CLASS_NAME="${TARGET%%#*}"
  METHOD_NAME=""
  [[ "$TARGET" == *"#"* ]] && METHOD_NAME="${TARGET#*#}"
  # Retrouve le nom complet de la classe (avec son paquet) depuis le fichier source
  FILE="$(find src/test/java -name "${CLASS_NAME##*.}.java" | head -n 1)"
  if [ -z "$FILE" ]; then
    echo "Classe de test introuvable : $CLASS_NAME" >&2
    exit 1
  fi
  FQCN="$(echo "${FILE#src/test/java/}" | sed 's#\.java$##; s#/#.#g')"
  if [ -n "$METHOD_NAME" ]; then
    SELECT=(--select-method "${FQCN}#${METHOD_NAME}")
  else
    SELECT=(--select-class "$FQCN")
  fi
fi

# Le code de sortie de JUnit (0 = tout passe) devient celui du script
java -jar "$JUNIT_CONSOLE" -cp "$RUN_CP" "${SELECT[@]}" --disable-ansi-colors --details=tree
