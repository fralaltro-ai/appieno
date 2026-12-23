#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ENV_FILE="$ROOT_DIR/.local/env.sh"

if [[ ! -f "$ENV_FILE" ]]; then
  echo "Ambiente non inizializzato. Esegui prima: ./scripts/setup-dev-env.sh" >&2
  exit 1
fi

# shellcheck disable=SC1090
source "$ENV_FILE"

cd "$ROOT_DIR"
./gradlew assembleDebug --console=plain

APK_PATH="$ROOT_DIR/app/build/outputs/apk/debug/app-debug.apk"
if [[ -f "$APK_PATH" ]]; then
  APK_SIZE="$(du -h "$APK_PATH" | cut -f1)"
  echo ""
  echo "APK debug generato:"
  echo "  Percorso:   $APK_PATH"
  echo "  Dimensione: $APK_SIZE"
else
  echo "ERRORE: APK non trovato in $APK_PATH" >&2
  exit 1
fi

if command -v adb >/dev/null 2>&1; then
  DEVICES="$(adb devices | awk 'NR>1 && $2=="device" {print $1}')"
  if [[ -n "$DEVICES" ]]; then
    echo ""
    echo "Dispositivo rilevato, installazione APK..."
    adb install -r "$APK_PATH"
    echo "Installazione completata."
  else
    echo ""
    echo "Nessun dispositivo Android connesso via adb. Puoi trasferire l'APK manualmente."
  fi
fi

echo ""
echo "Arresto daemon Gradle per liberare RAM..."
./gradlew --stop
