#!/usr/bin/env bash
set -euo pipefail

# Creates the release signing key of APPieno, once, and stores it as secrets of the
# "release" environment on GitHub (created by protect-repo.sh).
# The key stays outside the repository. Losing it means no more updates for installed apps.
# Usage: ./scripts/create-signing-key.sh [absolute folder]   (default: ~/appieno-signing)

cd "$(dirname "$0")/.."
if [[ -f .local/env.sh ]]; then source .local/env.sh; fi

DIR="${1:-$HOME/appieno-signing}"
KEYSTORE="$DIR/appieno-release.jks"
PASSWORD_FILE="$DIR/password.txt"
ALIAS="appieno"

for tool in keytool openssl gh; do
  command -v "$tool" >/dev/null || { echo "Missing tool: $tool" >&2; exit 1; }
done
gh auth status >/dev/null
SECRETS="$(gh secret list && gh secret list --env release)"

if [[ -e "$KEYSTORE" ]]; then
  echo "A key already exists in $DIR: keeping it and only updating the GitHub secrets."
elif grep -q '^KEYSTORE_BASE64' <<<"$SECRETS"; then
  # A new key would replace the real one, and installed apps could no longer be updated.
  echo "GitHub already has a signing key, but there is none in $DIR." >&2
  echo "Run this again with the folder that holds the real key. Nothing was changed." >&2
  exit 1
else
  umask 077
  mkdir -p "$DIR"
  if git -C "$DIR" rev-parse --is-inside-work-tree >/dev/null 2>&1; then
    echo "$DIR is inside a Git repository: choose another folder." >&2
    exit 1
  fi
  openssl rand -hex 24 > "$PASSWORD_FILE"
  # The certificate is public, so it holds the app name and no personal data.
  keytool -genkeypair -keystore "$KEYSTORE" -storetype PKCS12 -alias "$ALIAS" \
    -keyalg RSA -keysize 4096 -validity 10950 -dname "CN=APPieno" \
    -storepass:file "$PASSWORD_FILE"
fi

base64 < "$KEYSTORE" | tr -d '\n' | gh secret set KEYSTORE_BASE64 --env release
tr -d '\n' < "$PASSWORD_FILE" | gh secret set KEYSTORE_PASSWORD --env release
tr -d '\n' < "$PASSWORD_FILE" | gh secret set KEY_PASSWORD --env release
printf '%s' "$ALIAS" | gh secret set KEY_ALIAS --env release

keytool -list -v -keystore "$KEYSTORE" -alias "$ALIAS" -storepass:file "$PASSWORD_FILE" | grep "SHA256:"
echo
echo "Done. Now copy the whole folder $DIR to two safe places (for example a password"
echo "manager and an encrypted USB drive). Without it the app can never be updated again."
