#!/usr/bin/env bash
# Works out the next version from the commits since the last tag, then updates
# app/build.gradle.kts and CHANGELOG.md. It never commits, tags or pushes.
# Usage: ./scripts/bump-version.sh [patch|minor|major]   (the argument overrides the rules)
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."

GRADLE_FILE="app/build.gradle.kts"
STORE_DIR="fastlane/metadata/android"
# Only these paths can change what ends up in the APK.
SHIPPED=(app/src/main app/build.gradle.kts app/proguard-rules.pro gradle build.gradle.kts settings.gradle.kts gradle.properties)

fail() { echo "ERRORE: $*" >&2; exit 1; }

LEVEL="${1:-}"
case "$LEVEL" in "" | patch | minor | major) ;; *) fail "uso: $0 [patch|minor|major]" ;; esac

CURRENT="$(sed -nE 's/^ *versionName = "([0-9]+\.[0-9]+\.[0-9]+)"$/\1/p' "$GRADLE_FILE")"
CODE="$(sed -nE 's/^ *versionCode = ([0-9]+)$/\1/p' "$GRADLE_FILE")"
[[ -n "$CURRENT" && -n "$CODE" ]] || fail "versione non trovata in $GRADLE_FILE."

# A version that has no tag yet was already bumped: a second run would skip a number.
TAG="v$CURRENT"
git rev-parse -q --verify "refs/tags/$TAG" >/dev/null \
  || fail "manca il tag $TAG: la versione $CURRENT non è ancora stata pubblicata."
[[ -z "$(git status --porcelain -- "${SHIPPED[@]}")" ]] \
  || fail "ci sono modifiche all'app non ancora nei commit: il calcolo le ignorerebbe."

if [[ -z "$LEVEL" ]]; then
  if git diff --quiet "$TAG" HEAD -- "${SHIPPED[@]}"; then
    echo "Da $TAG non è cambiato nulla che finisca nell'APK: nessuna nuova versione."
    exit 0
  fi
  SUBJECTS="$(git log --format=%s "$TAG..HEAD" -- "${SHIPPED[@]}")"
  BODIES="$(git log --format=%b "$TAG..HEAD" -- "${SHIPPED[@]}")"
  LEVEL="patch"
  if grep -qE '^feat(\([^)]*\))?:' <<<"$SUBJECTS"; then LEVEL="minor"; fi
  if grep -qE '^[a-z]+(\([^)]*\))?!:' <<<"$SUBJECTS" || grep -qE '^BREAKING[ -]CHANGE:' <<<"$BODIES"; then
    # Before 1.0.0 SemVer allows breaking changes in a minor version; 1.0.0 is a deliberate choice.
    if [[ "$CURRENT" == 0.* ]]; then LEVEL="minor"; else LEVEL="major"; fi
  fi
fi

IFS=. read -r MAJOR MINOR PATCH <<<"$CURRENT"
case "$LEVEL" in
  major) NEXT="$((MAJOR + 1)).0.0" ;;
  minor) NEXT="$MAJOR.$((MINOR + 1)).0" ;;
  patch) NEXT="$MAJOR.$MINOR.$((PATCH + 1))" ;;
esac
# A trial version released from another branch may already have used a higher code.
LAST_CODE="$CODE"
for tag in $(git tag -l 'v*'); do
  TAG_CODE="$(git show "$tag:$GRADLE_FILE" | sed -nE 's/^ *versionCode = ([0-9]+)$/\1/p')"
  if [[ -n "$TAG_CODE" && "$TAG_CODE" -gt "$LAST_CODE" ]]; then LAST_CODE="$TAG_CODE"; fi
done
NEXT_CODE="$((LAST_CODE + 1))"
echo "Versione $CURRENT ($CODE) -> $NEXT ($NEXT_CODE), incremento $LEVEL"

awk '/^## \[Unreleased\]/ { on = 1; next } /^## \[/ { on = 0 } on && /^- / { n++ } END { exit !n }' CHANGELOG.md \
  || fail "la sezione [Unreleased] di CHANGELOG.md è vuota."
for dir in "$STORE_DIR"/*/; do
  NOTES="${dir}changelogs/$NEXT_CODE.txt"
  [[ -s "$NOTES" ]] || fail "scrivi prima le novità per gli store in $NOTES."
  # Google Play limit.
  [[ "$(LC_ALL=en_US.UTF-8 wc -m < "$NOTES")" -le 500 ]] || fail "$NOTES supera i 500 caratteri."
done

NEXT="$NEXT" NEXT_CODE="$NEXT_CODE" perl -pi -e \
  's/^( *versionCode = )\d+$/$1$ENV{NEXT_CODE}/; s/^( *versionName = ")[^"]+"$/$1$ENV{NEXT}"/' "$GRADLE_FILE"
NEXT="$NEXT" TODAY="$(date +%F)" perl -pi -e \
  's/^## \[Unreleased\]$/## [Unreleased]\n\n## [$ENV{NEXT}] - $ENV{TODAY}/' CHANGELOG.md

echo "Aggiornati $GRADLE_FILE e CHANGELOG.md. Dopo il controllo:"
echo "  git commit -am \"chore(release): $NEXT\""
echo "  git tag -a v$NEXT -m \"Release v$NEXT\""
echo "  git push origin main v$NEXT"
