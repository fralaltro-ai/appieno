#!/usr/bin/env bash
# Fails when a change breaks a rule that F-Droid, Google Play or the privacy policy rely on.
# The CI runs it on every pull request. Needs a JDK for Gradle (locally: source .local/env.sh).
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."

MANIFEST="app/src/main/AndroidManifest.xml"
GRADLE_FILE="app/build.gradle.kts"
FAILED=0

fail() { echo "ERRORE: $*" >&2; FAILED=1; }
# Arguments: file, extended regex that must match a whole line, message.
require() { grep -qE "^[[:space:]]*$2[[:space:]]*>?$" "$1" || fail "$3 ($1)"; }

require "$MANIFEST" 'android:allowBackup="false"' "allowBackup deve restare false"
require "$MANIFEST" 'android:usesCleartextTraffic="false"' "il traffico in chiaro deve restare vietato"
require "$GRADLE_FILE" 'includeInApk = false' "dependenciesInfo deve restare spento per l'APK"
require "$GRADLE_FILE" 'includeInBundle = false' "dependenciesInfo deve restare spento per il bundle"
require "$GRADLE_FILE" 'targetSdk = 36' "targetSdk deve restare 36"

if grep -rn --include=AndroidManifest.xml "ACCESS_BACKGROUND_LOCATION" app/src; then
  fail "la posizione in background non è ammessa"
fi
if git ls-files | grep -iE '\.(jks|keystore|p12|pfx)$|(^|/)(google-services\.json|keystore\.properties)$'; then
  fail "chiavi e configurazioni private non vanno nel repository"
fi

# The resolved tree also shows what other libraries bring along.
FORBIDDEN='com\.google\.(android\.(gms|play)|firebase|mlkit)|com\.(crashlytics|facebook|appsflyer|adjust|mixpanel|amplitude|segment|flurry|onesignal|bugsnag|applovin)|io\.(fabric|sentry)'
TREE="$(./gradlew -q :app:dependencies --configuration releaseRuntimeClasspath --console=plain)"
# Without a library that is always there, an empty or changed output would pass unnoticed.
grep -q 'com\.squareup\.okhttp3:okhttp' <<<"$TREE" || fail "albero delle dipendenze non leggibile"
if grep -E "$FORBIDDEN" <<<"$TREE"; then
  fail "librerie proprietarie, di tracciamento o pubblicità non ammesse"
fi

[[ "$FAILED" == 0 ]] || exit 1
echo "Invarianti rispettati."
