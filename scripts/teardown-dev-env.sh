#!/usr/bin/env bash
set -euo pipefail

# Stop Gradle daemons and remove isolated SDK, caches, and build outputs.

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ENV_FILE="$ROOT_DIR/.local/env.sh"

if [[ -f "$ENV_FILE" ]]; then
  # shellcheck disable=SC1090
  source "$ENV_FILE"
fi

if [[ -x "$ROOT_DIR/gradlew" ]]; then
  echo "Arresto daemon Gradle..."
  (cd "$ROOT_DIR" && ./gradlew --stop) || true
fi

echo "Rimozione ambiente isolato, cache Gradle e output di build..."
rm -rf \
  "$ROOT_DIR/.local/android-sdk" \
  "$ROOT_DIR/.local/env.sh" \
  "$ROOT_DIR/.local/gradle-bootstrap" \
  "$ROOT_DIR/.gradle" \
  "$ROOT_DIR/app/build" \
  "$ROOT_DIR/build" \
  "$ROOT_DIR/local.properties"

if [[ -d "$ROOT_DIR/.local" && -z "$(ls -A "$ROOT_DIR/.local")" ]]; then
  rmdir "$ROOT_DIR/.local"
fi

echo "Pulizia completata. Il codice sorgente non e' stato toccato."
echo "Per ricreare l'ambiente: ./scripts/setup-dev-env.sh"
