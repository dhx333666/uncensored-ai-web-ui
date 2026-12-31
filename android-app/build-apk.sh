#!/data/data/com.termux/files/usr/bin/bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")" && pwd)"
BUILD="$ROOT/build"
SDK_JAR="${SDK_JAR:-/data/data/com.termux/files/usr/share/java/android.jar}"
D8_JAR="${D8_JAR:-/data/data/com.termux/files/usr/tmp/opencode/r8.jar}"
OUT="$ROOT/LocalAI.apk"
rm -rf "$BUILD"; mkdir -p "$BUILD/gen" "$BUILD/classes" "$BUILD/out"

echo "[1/6] aapt package"
aapt package -f -m -J "$BUILD/gen" -M "$ROOT/AndroidManifest.xml" -S "$ROOT/res" -I "$SDK_JAR"
echo "[2/6] compile java"
find "$ROOT/src" "$BUILD/gen" -name "*.java" > "$BUILD/sources.txt"
ecj -d "$BUILD/classes" -source 1.8 -target 1.8 -classpath "$SDK_JAR" @"$BUILD/sources.txt"
echo "[3/6] dex"
find "$BUILD/classes" -name "*.class" > "$BUILD/classes.txt"
java -cp "$D8_JAR" com.android.tools.r8.D8 --lib "$SDK_JAR" --output "$BUILD/out" --min-api 24 @"$BUILD/classes.txt"
echo "[4/6] package apk"
aapt package -f -M "$ROOT/AndroidManifest.xml" -S "$ROOT/res" -I "$SDK_JAR" -F "$BUILD/LocalAI-unsigned.apk" "$BUILD/out"
echo "[5/6] zipalign"
zipalign -f -p 4 "$BUILD/LocalAI-unsigned.apk" "$BUILD/LocalAI-aligned.apk"
echo "[6/6] sign"
KEYSTORE="$ROOT/debug.keystore"
if [ ! -f "$KEYSTORE" ]; then
  keytool -genkeypair -v -keystore "$KEYSTORE" -storepass android -keypass android -alias localai -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=LocalAI, OU=Local, O=LocalAI, L=Local, S=Local, C=ID" >/dev/null 2>&1
fi
apksigner sign --ks "$KEYSTORE" --ks-pass pass:android --key-pass pass:android --out "$OUT" "$BUILD/LocalAI-aligned.apk"
apksigner verify "$OUT" && echo "OK: $OUT"
ls -lh "$OUT"
