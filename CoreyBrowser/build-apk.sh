#!/usr/bin/env bash
set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "$0")" && pwd)"
SDK_DIR="${COREY_ANDROID_SDK:-${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}}"
if [[ -z "$SDK_DIR" ]]; then
  printf 'Set COREY_ANDROID_SDK to your Android SDK root.\n' >&2
  exit 1
fi

ANDROID_JAR="$SDK_DIR/platforms/android-35/android.jar"
BUILD_TOOLS="$SDK_DIR/build-tools/35.0.0"
if [[ ! -f "$ANDROID_JAR" || ! -x "$BUILD_TOOLS/aapt2" ]]; then
  printf 'Install Android SDK platform 35 and build-tools 35.0.0.\n' >&2
  exit 1
fi

OUTPUT="$PROJECT_DIR/build"
mkdir -p "$OUTPUT/classes" "$OUTPUT/dex" "$OUTPUT/generated"
"$BUILD_TOOLS/aapt2" compile --dir "$PROJECT_DIR/app/src/main/res" -o "$OUTPUT/resources.zip"
"$BUILD_TOOLS/aapt2" link -o "$OUTPUT/base.apk" \
  -I "$ANDROID_JAR" --manifest "$PROJECT_DIR/app/src/main/AndroidManifest.xml" \
  --min-sdk-version 23 --target-sdk-version 35 \
  --java "$OUTPUT/generated" "$OUTPUT/resources.zip"

mapfile -d '' JAVA_FILES < <(find "$PROJECT_DIR/app/src/main/java" "$OUTPUT/generated" -type f -name '*.java' -print0)
java -m jdk.compiler/com.sun.tools.javac.Main -source 8 -target 8 \
  -classpath "$ANDROID_JAR" -d "$OUTPUT/classes" "${JAVA_FILES[@]}"
mapfile -d '' CLASS_FILES < <(find "$OUTPUT/classes" -type f -name '*.class' -print0)
"$BUILD_TOOLS/d8" --min-api 23 --lib "$ANDROID_JAR" \
  --output "$OUTPUT/dex" "${CLASS_FILES[@]}"

cp "$OUTPUT/base.apk" "$OUTPUT/unaligned.apk"
(cd "$OUTPUT/dex" && zip -q -j "$OUTPUT/unaligned.apk" classes.dex)
"$BUILD_TOOLS/zipalign" -f -p 4 "$OUTPUT/unaligned.apk" "$OUTPUT/CoreyBrowser-unsigned.apk"

KEYSTORE="$PROJECT_DIR/signing/coreybrowser-dev.jks"
if [[ ! -f "$KEYSTORE" ]]; then
  mkdir -p "$PROJECT_DIR/signing"
  keytool -genkeypair -keystore "$KEYSTORE" -storepass coreybrowser -keypass coreybrowser \
    -alias coreybrowser -keyalg RSA -keysize 2048 -validity 10000 \
    -dname 'CN=CoreyBrowser Development,O=Personal Browser,C=US' -noprompt >/dev/null
fi

cp "$OUTPUT/CoreyBrowser-unsigned.apk" "$OUTPUT/CoreyBrowser.apk"
"$BUILD_TOOLS/apksigner" sign --ks "$KEYSTORE" --ks-key-alias coreybrowser \
  --ks-pass pass:coreybrowser --key-pass pass:coreybrowser "$OUTPUT/CoreyBrowser.apk"
"$BUILD_TOOLS/apksigner" verify --verbose "$OUTPUT/CoreyBrowser.apk"
printf 'Built %s\n' "$OUTPUT/CoreyBrowser.apk"
