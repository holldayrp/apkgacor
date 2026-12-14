#!/bin/bash
# Rakit WebView.apk tanpa Gradle/Android Studio.
# Butuh: JAVA_HOME (JDK 17) dan ANDROID_HOME (platform 34 + build-tools 34.0.0).
set -e
D="$(cd "$(dirname "$0")" && pwd)"
: "${JAVA_HOME:?set JAVA_HOME ke JDK 17}"
: "${ANDROID_HOME:?set ANDROID_HOME ke folder SDK}"
BT="$ANDROID_HOME/build-tools/34.0.0"
AJ="$ANDROID_HOME/platforms/android-34/android.jar"
export PATH="$JAVA_HOME/bin:$PATH"
W="$(mktemp -d)"; trap 'rm -rf "$W"' EXIT
mkdir -p "$W/res" "$W/classes" "$W/dex" "$W/gen"
"$BT/aapt2" compile --dir "$D/res" -o "$W/res/res.zip"
"$BT/aapt2" link -o "$W/unsigned.apk" -I "$AJ" --manifest "$D/AndroidManifest.xml" --java "$W/gen" \
  --min-sdk-version 24 --target-sdk-version 34 --version-code 4 --version-name 1.3 \
  "$W/res/res.zip"
javac -encoding UTF-8 -source 8 -target 8 -classpath "$AJ" -d "$W/classes" \
  "$W/gen/com/mrg/webview/R.java" \
  "$D/src/com/mrg/webview/MainActivity.java"
"$BT/d8" --lib "$AJ" --min-api 24 --output "$W/dex" "$W"/classes/com/mrg/webview/*.class
(cd "$W/dex" && zip -q ../unsigned.apk classes.dex)
"$BT/zipalign" -f 4 "$W/unsigned.apk" "$W/aligned.apk"
"$BT/apksigner" sign --ks "$D/debug.keystore" --ks-pass pass:android --key-pass pass:android \
  --out "$D/../WebView.apk" "$W/aligned.apk"
"$BT/apksigner" verify "$D/../WebView.apk" && echo "OK: $D/../WebView.apk"
