#!/usr/bin/env bash
set -euo pipefail

PROJECT_DIR="/home/antigravity/PrivacyShieldPro"
SDK_DIR="/opt/android-sdk"
BUILD_TOOLS="$SDK_DIR/build-tools/35.0.0"
ANDROID_JAR="$SDK_DIR/platforms/android-35/android.jar"

OUT_DIR="$PROJECT_DIR/build"
GEN_DIR="$OUT_DIR/gen"
OBJ_DIR="$OUT_DIR/obj"
DEX_DIR="$OUT_DIR/dex"
RES_ZIP="$OUT_DIR/compiled_res.zip"
UNSIGNED_APK="$OUT_DIR/unsigned.apk"
ALIGNED_APK="$OUT_DIR/aligned.apk"
FINAL_APK="$PROJECT_DIR/PrivacyShieldPro-v2.0.apk"
KEYSTORE="$OUT_DIR/release.jks"

rm -rf "$GEN_DIR" "$OBJ_DIR" "$DEX_DIR" "$RES_ZIP" "$UNSIGNED_APK" "$ALIGNED_APK" "$FINAL_APK"
mkdir -p "$GEN_DIR" "$OBJ_DIR" "$DEX_DIR"

echo "[1/6] Compiling resources with aapt2..."
"$BUILD_TOOLS/aapt2" compile --dir "$PROJECT_DIR/res" -o "$RES_ZIP"

echo "[2/6] Linking resources and generating R.java..."
"$BUILD_TOOLS/aapt2" link \
  -I "$ANDROID_JAR" \
  --manifest "$PROJECT_DIR/AndroidManifest.xml" \
  --java "$GEN_DIR" \
  --min-sdk-version 24 \
  --target-sdk-version 35 \
  --auto-add-overlay \
  -o "$UNSIGNED_APK" \
  "$RES_ZIP"

echo "[3/6] Compiling Java sources..."
mapfile -t JAVA_FILES < <(find "$PROJECT_DIR/src" "$GEN_DIR" -name "*.java")
javac --release 8 -encoding UTF-8 -Xlint:none -cp "$ANDROID_JAR" -d "$OBJ_DIR" "${JAVA_FILES[@]}"

echo "[4/6] Dexing bytecode with d8..."
mapfile -t CLASS_FILES < <(find "$OBJ_DIR" -name "*.class")
"$BUILD_TOOLS/d8" --release --min-api 24 --lib "$ANDROID_JAR" --output "$DEX_DIR" "${CLASS_FILES[@]}"

echo "[5/6] Packaging and aligning APK..."
(cd "$DEX_DIR" && zip -q -u "$UNSIGNED_APK" classes.dex)
"$BUILD_TOOLS/zipalign" -f -p 4 "$UNSIGNED_APK" "$ALIGNED_APK"

echo "[6/6] Signing and verifying APK..."
if [ ! -f "$KEYSTORE" ]; then
  keytool -genkeypair -v -keystore "$KEYSTORE" \
    -storepass android123 -keypass android123 -alias privacyshieldpro \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=PrivacyShieldPro,O=Personal,C=EG" >/dev/null 2>&1
fi

"$BUILD_TOOLS/apksigner" sign \
  --ks "$KEYSTORE" --ks-pass pass:android123 --key-pass pass:android123 \
  --ks-key-alias privacyshieldpro \
  --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true \
  --out "$FINAL_APK" "$ALIGNED_APK"

"$BUILD_TOOLS/apksigner" verify --verbose "$FINAL_APK"
echo ""
echo "=== APK Build Complete ==="
ls -lh "$FINAL_APK"
"$BUILD_TOOLS/aapt2" dump badging "$FINAL_APK" | head -n 22
