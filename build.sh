#!/bin/sh
set -eu
cd "$(dirname "$0")"
BT="$HOME/Library/Android/sdk/build-tools/34.0.0"
JAR="$HOME/Library/Android/sdk/platforms/android-34/android.jar"

# Card texts and audio are not in the repository: see README.
[ -f res/values/card_texts.xml ] || cp card_texts.sample.xml res/values/card_texts.xml
[ -f debug.keystore ] || keytool -genkeypair -keystore debug.keystore -alias androiddebugkey -storepass android \
    -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug"

rm -rf build
mkdir -p build/gen build/classes build/dex
"$BT/aapt2" compile --dir res -o build/res.zip
"$BT/aapt2" link -o build/base.apk -I "$JAR" --manifest AndroidManifest.xml --java build/gen build/res.zip
javac -encoding UTF-8 --release 8 -parameters -Xlint:-options -classpath "$JAR" -d build/classes src/*.java build/gen/com/bunker/audio/R.java
"$BT/d8" --min-api 21 --lib "$JAR" --output build/dex $(find build/classes -name '*.class')
zip -qj build/base.apk build/dex/classes.dex
"$BT/zipalign" -f 4 build/base.apk build/aligned.apk
"$BT/apksigner" sign --ks debug.keystore --ks-key-alias androiddebugkey \
    --ks-pass pass:android --key-pass pass:android --out BunkerAudio.apk build/aligned.apk
echo "Built BunkerAudio.apk"
