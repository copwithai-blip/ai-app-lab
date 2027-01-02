#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "$0")" && pwd)"
SDK="${ANDROID_HOME:-/opt/android-sdk}"
BUILD_TOOLS="$SDK/build-tools/35.0.0"
PLATFORM="$SDK/platforms/android-35/android.jar"

OUT="$ROOT/build"
rm -rf "$OUT"
mkdir -p "$OUT/gen" "$OUT/classes" "$OUT/compiled_res" "$OUT/dex"

echo "1) Compiling resources with aapt2..."
"$BUILD_TOOLS/aapt2" compile --dir "$ROOT/res" -o "$OUT/compiled_res.zip"

echo "2) Linking resources and generating R.java..."
"$BUILD_TOOLS/aapt2" link \
    -o "$OUT/unsigned.apk" \
    -I "$PLATFORM" \
    --manifest "$ROOT/AndroidManifest.xml" \
    --java "$OUT/gen" \
    --auto-add-overlay \
    "$OUT/compiled_res.zip"

echo "3) Compiling Java sources..."
find "$ROOT/src" "$OUT/gen" -name "*.java" > "$OUT/sources.txt"
javac --release 11 -classpath "$PLATFORM" -d "$OUT/classes" @"$OUT/sources.txt"

echo "4) Converting classes to DEX with d8..."
find "$OUT/classes" -name "*.class" > "$OUT/classes.txt"
"$BUILD_TOOLS/d8" --min-api 26 --lib "$PLATFORM" --output "$OUT/dex" $(cat "$OUT/classes.txt")

echo "5) Packaging classes.dex into APK..."
cp "$OUT/unsigned.apk" "$OUT/with_dex.apk"
zip -q -j "$OUT/with_dex.apk" "$OUT/dex/classes.dex"

echo "6) Aligning APK..."
"$BUILD_TOOLS/zipalign" -f -p 4 "$OUT/with_dex.apk" "$OUT/aligned.apk"

KEYSTORE="$ROOT/popcal.jks"
if [ ! -f "$KEYSTORE" ]; then
    echo "Generating local signing keystore ($KEYSTORE)..."
    keytool -genkeypair -v \
        -keystore "$KEYSTORE" \
        -alias popcal \
        -keyalg RSA -keysize 2048 -validity 10000 \
        -storepass popcal2026 -keypass popcal2026 \
        -dname "CN=Pop Cal, O=copwithai, C=IN" >/dev/null 2>&1
fi

echo "7) Signing APK (v1 + v2 + v3)..."
FINAL_APK="$ROOT/PopCal-v1.0.0.apk"
"$BUILD_TOOLS/apksigner" sign \
    --ks "$KEYSTORE" \
    --ks-key-alias popcal \
    --ks-pass pass:popcal2026 \
    --key-pass pass:popcal2026 \
    --v1-signing-enabled true \
    --v2-signing-enabled true \
    --v3-signing-enabled true \
    --out "$FINAL_APK" \
    "$OUT/aligned.apk"

echo "8) Verifying APK signature..."
"$BUILD_TOOLS/apksigner" verify --verbose "$FINAL_APK" | head -n 12
ls -lh "$FINAL_APK"
