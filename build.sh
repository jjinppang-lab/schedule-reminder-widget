#!/bin/bash
set -euo pipefail
: "${KS_PASS:?Set KS_PASS to the keystore password}"
cd "$(dirname "$0")"
ROOT="$PWD"
export JAVA_HOME="$PWD/tools/jdk"
export PATH="$JAVA_HOME/bin:$PATH"
BT="$PWD/tools/sdk/build-tools/34.0.0"
ANDROID_JAR="$PWD/tools/sdk/platforms/android-34/android.jar"
rm -rf app/build && mkdir -p app/build/compiled app/build/gen app/build/classes app/build/dex
"$BT/aapt2" compile --dir app/res -o app/build/compiled/res.zip
"$BT/aapt2" link -o app/build/unsigned.apk -I "$ANDROID_JAR" --manifest app/AndroidManifest.xml --java app/build/gen --min-sdk-version 26 --target-sdk-version 34 --version-code 17 --version-name 2.6 app/build/compiled/res.zip
find app/src app/build/gen -name '*.java' > app/build/sources.txt
javac -encoding UTF-8 -source 17 -target 17 -classpath "$ANDROID_JAR" -d app/build/classes @app/build/sources.txt
"$BT/d8" --lib "$ANDROID_JAR" --min-api 26 --output app/build/dex $(find app/build/classes -name '*.class')
cd app/build/dex && zip -q ../unsigned.apk classes.dex && cd ../../..
"$BT/zipalign" -f -p 4 app/build/unsigned.apk app/build/aligned.apk
if [ ! -f keystore.jks ]; then
  keytool -genkeypair -keystore keystore.jks -alias jo -keyalg RSA -keysize 2048 -validity 10000 -storepass "$KS_PASS" -keypass "$KS_PASS" -dname "CN=JO Schedule Widget, O=Personal, C=KR"
fi
"$BT/apksigner" sign --ks keystore.jks --ks-pass "pass:$KS_PASS" --key-pass "pass:$KS_PASS" --out "$ROOT/../schedule-reminder-v2.6.apk" app/build/aligned.apk
"$BT/apksigner" verify --verbose --print-certs "$ROOT/../schedule-reminder-v2.6.apk"
"$BT/aapt2" dump badging "$ROOT/../schedule-reminder-v2.6.apk" | head -30
ls -lh "$ROOT/../schedule-reminder-v2.6.apk"
