#!/usr/bin/env bash
set -euo pipefail

# Setup isolated, lightweight Android CLI dev environment for PrezzoPieno.
# Usage:
#   ./scripts/setup-dev-env.sh            # Reuse ANDROID_HOME/ANDROID_SDK_ROOT if valid, else install isolated
#   ./scripts/setup-dev-env.sh --isolated # Always install into .local/android-sdk

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
LOCAL_DIR="$ROOT_DIR/.local"
ISOLATED_SDK="$LOCAL_DIR/android-sdk"
ENV_FILE="$LOCAL_DIR/env.sh"
CMDLINE_TOOLS_VERSION="11076708"
FORCE_ISOLATED=false

for arg in "$@"; do
  case "$arg" in
    --isolated) FORCE_ISOLATED=true ;;
    *)
      echo "Argomento sconosciuto: $arg" >&2
      echo "Uso: $0 [--isolated]" >&2
      exit 1
      ;;
  esac
done

mkdir -p "$LOCAL_DIR"

# --- 1. Detect JDK 17 or 21 (Gradle 8.x compatible) ---
java_major_version() {
  local java_bin="$1"
  if [[ ! -x "$java_bin" ]]; then
    return 1
  fi
  local ver_line
  ver_line="$("$java_bin" -version 2>&1 | head -n 1 || true)"
  if [[ "$ver_line" =~ version\ \"([0-9]+)(\.[0-9]+)? ]]; then
    echo "${BASH_REMATCH[1]}"
    return 0
  fi
  return 1
}

is_supported_jdk() {
  local home="$1"
  if [[ -z "$home" || ! -x "$home/bin/java" ]]; then
    return 1
  fi
  local major
  major="$(java_major_version "$home/bin/java" || true)"
  [[ "$major" == "17" || "$major" == "21" ]]
}

DETECTED_JAVA_HOME=""
CANDIDATES=()

if [[ -n "${JAVA_HOME:-}" ]]; then
  CANDIDATES+=("$JAVA_HOME")
fi

if command -v /usr/libexec/java_home >/dev/null 2>&1; then
  for v in 17 21; do
    jh="$(/usr/libexec/java_home -v "$v" 2>/dev/null || true)"
    [[ -n "$jh" ]] && CANDIDATES+=("$jh")
  done
fi

CANDIDATES+=(
  "/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home"
  "/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home"
  "/usr/local/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home"
  "/usr/local/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home"
)

if [[ -d "/usr/lib/jvm" ]]; then
  for d in /usr/lib/jvm/java-17* /usr/lib/jvm/temurin-17* /usr/lib/jvm/java-21* /usr/lib/jvm/temurin-21*; do
    [[ -d "$d" ]] && CANDIDATES+=("$d")
  done
fi

for candidate in "${CANDIDATES[@]}"; do
  if is_supported_jdk "$candidate"; then
    DETECTED_JAVA_HOME="$candidate"
    break
  fi
done

if [[ -z "$DETECTED_JAVA_HOME" ]]; then
  echo "ERRORE: JDK 17 (o 21) non trovato." >&2
  echo "Gradle 8.x richiede JDK 17 o 21 (non JDK 25+)." >&2
  if [[ "$(uname -s)" == "Darwin" ]]; then
    echo "Installa su macOS: brew install openjdk@17" >&2
  else
    echo "Installa su Debian/Ubuntu: sudo apt-get install -y openjdk-17-jdk" >&2
    echo "Installa su Fedora: sudo dnf install -y java-17-openjdk-devel" >&2
  fi
  exit 1
fi

echo "JDK rilevato: $DETECTED_JAVA_HOME ($("$DETECTED_JAVA_HOME/bin/java" -version 2>&1 | head -n 1))"

# --- 2. Resolve Android SDK ---
has_valid_sdk() {
  local sdk="$1"
  [[ -n "$sdk" && -d "$sdk/platforms/android-35" && -d "$sdk/build-tools/35.0.0" && -d "$sdk/platform-tools" ]]
}

SDK_DIR=""
if [[ "$FORCE_ISOLATED" == false ]]; then
  for env_sdk in "${ANDROID_HOME:-}" "${ANDROID_SDK_ROOT:-}"; do
    if has_valid_sdk "$env_sdk"; then
      SDK_DIR="$env_sdk"
      echo "Riutilizzo Android SDK esistente: $SDK_DIR"
      break
    fi
  done
fi

if [[ -z "$SDK_DIR" ]]; then
  SDK_DIR="$ISOLATED_SDK"
  echo "Configurazione Android SDK isolato in: $SDK_DIR"

  OS_NAME="$(uname -s)"
  case "$OS_NAME" in
    Darwin) TOOLS_OS="mac" ;;
    Linux)  TOOLS_OS="linux" ;;
    *)
      echo "Sistema operativo non supportato: $OS_NAME" >&2
      exit 1
      ;;
  esac

  SDKMANAGER="$SDK_DIR/cmdline-tools/latest/bin/sdkmanager"
  if [[ ! -x "$SDKMANAGER" ]]; then
    ZIP_NAME="commandlinetools-${TOOLS_OS}-${CMDLINE_TOOLS_VERSION}_latest.zip"
    DOWNLOAD_URL="https://dl.google.com/android/repository/${ZIP_NAME}"
    TMP_ZIP="$LOCAL_DIR/$ZIP_NAME"
    TMP_EXTRACT="$LOCAL_DIR/cmdline-extract"

    echo "Download Android Command-Line Tools ($TOOLS_OS)..."
    curl -fL --progress-bar "$DOWNLOAD_URL" -o "$TMP_ZIP"

    rm -rf "$TMP_EXTRACT" "$SDK_DIR/cmdline-tools/latest"
    mkdir -p "$TMP_EXTRACT" "$SDK_DIR/cmdline-tools"
    unzip -q "$TMP_ZIP" -d "$TMP_EXTRACT"
    mv "$TMP_EXTRACT/cmdline-tools" "$SDK_DIR/cmdline-tools/latest"
    rm -rf "$TMP_EXTRACT" "$TMP_ZIP"
  fi

  export JAVA_HOME="$DETECTED_JAVA_HOME"
  export PATH="$JAVA_HOME/bin:$SDK_DIR/cmdline-tools/latest/bin:$SDK_DIR/platform-tools:$PATH"

  echo "Accettazione licenze Android SDK..."
  set +o pipefail
  yes | "$SDKMANAGER" --sdk_root="$SDK_DIR" --licenses >/dev/null
  set -o pipefail

  echo "Installazione platform-tools, platforms;android-35, build-tools;35.0.0..."
  "$SDKMANAGER" --sdk_root="$SDK_DIR" \
    "platform-tools" \
    "platforms;android-35" \
    "build-tools;35.0.0"
fi

# --- 3. Write local.properties and .local/env.sh ---
cat > "$ROOT_DIR/local.properties" <<EOF
## Generato automaticamente da scripts/setup-dev-env.sh (ignorato da git)
sdk.dir=$SDK_DIR
EOF

cat > "$ENV_FILE" <<EOF
export JAVA_HOME="$DETECTED_JAVA_HOME"
export ANDROID_HOME="$SDK_DIR"
export ANDROID_SDK_ROOT="$SDK_DIR"
export PATH="$DETECTED_JAVA_HOME/bin:$SDK_DIR/cmdline-tools/latest/bin:$SDK_DIR/platform-tools:\$PATH"
EOF

echo ""
echo "Ambiente pronto!"
echo "  JAVA_HOME=$DETECTED_JAVA_HOME"
echo "  ANDROID_HOME=$SDK_DIR"
echo "  local.properties aggiornato."
echo "Per caricare le variabili in shell: source .local/env.sh"
