# Guida di Sviluppo — APPieno

L'ambiente di sviluppo è pensato per essere **leggero, isolato, replicabile ed eliminabile**: non richiede Android Studio né un emulatore.

## Prerequisiti
- macOS o Linux
- **JDK 17 o 21** (Gradle 8.14.9 non supporta JDK 25+):
  - macOS: `brew install openjdk@17` (oppure `openjdk@21` se già installato)
  - Debian/Ubuntu: `sudo apt-get install -y openjdk-17-jdk`
- Strumenti standard: `curl`, `unzip`, `git` (e `adb` per installazione via cavo/Wi-Fi).

## Setup iniziale (isolato)
```bash
./scripts/setup-dev-env.sh --isolated
```
Lo script:
1. Rileva JDK 17/21 compatibile e scrive `.local/env.sh`.
2. Scarica gli Android Command-Line Tools minimali in `.local/android-sdk`.
3. Accetta le licenze e installa solo `platform-tools`, `platforms;android-36` e `build-tools;36.0.0`.
4. Genera automaticamente `local.properties` (ignorato da git).

Se hai già `ANDROID_HOME` o `ANDROID_SDK_ROOT` valido, omettendo `--isolated` lo script lo riutilizza.

## Build, Test e Installazione su telefono reale
```bash
source .local/env.sh
./gradlew testDebugUnitTest --console=plain
./gradlew lintDebug --console=plain
./gradlew assembleDebug --console=plain
./gradlew assembleRelease --console=plain
./scripts/check-invariants.sh   # regole FOSS e Play, come nella CI
./gradlew --stop
```

Per compilare, installare su dispositivo Android connesso via USB/Wi-Fi e liberare subito la RAM:
```bash
./scripts/build-and-install.sh
```

## Profilo memoria ridotto
`gradle.properties` limita i daemon Gradle (`-Xmx2048m`, metaspace fino a 1 GB: con 512 MB lint e R8 si fermano), Kotlin (`-Xmx1024m`), il numero di worker (`2`) e imposta un timeout di inattività di 2 minuti. Esegui sempre `./gradlew --stop` a fine sessione.

## Rimozione completa dell'ambiente
```bash
./scripts/teardown-dev-env.sh
```
Elimina `.local/android-sdk`, `.local/env.sh`, `.gradle/`, `app/build/`, `build/` e `local.properties` lasciando intatto il codice sorgente.
