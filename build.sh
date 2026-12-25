#!/bin/sh
set -eu
cd "$(dirname "$0")"
BT="$HOME/Library/Android/sdk/build-tools/34.0.0"
JAR="$HOME/Library/Android/sdk/platforms/android-34/android.jar"

# Card texts and audio are not in the repository: see README.
[ -f res/values/card_texts.xml ] || cp card_texts.sample.xml res/values/card_texts.xml
[ -f debug.keystore ] || keytool -genkeypair -keystore debug.keystore -alias androiddebugkey -storepass android \
    -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug"

# Recordings are packed encrypted so they cannot be played straight out of the unzipped APK.
[ -f audio.key ] || (umask 077; openssl rand -hex 16 > audio.key)
key=$(cat audio.key)
case $key in *[!0-9a-f]*) key= ;; esac
[ ${#key} -eq 32 ] || { echo "audio.key must be 32 hex digits" >&2; exit 1; }

rm -rf build
mkdir -p build/gen/com/bunker/audio build/classes build/dex
cp -R res build/res
for mp3 in build/res/raw/dis_*.mp3; do
    [ -f "$mp3" ] || continue
    num=${mp3##*_}
    # IV = card number in the two high bytes (MainActivity.open must match); expr reads "008" as decimal
    iv=$(printf '%04x%028d' "$(expr "${num%.mp3}" + 0)" 0)
    openssl enc -aes-128-ctr -K "$key" -iv "$iv" -in "$mp3" -out "${mp3%.mp3}.bin"
    rm "$mp3"
done

# The key goes into the APK as two XOR shares, split differently on every build.
mask=$(openssl rand -hex 16)
a= b= i=1
while [ $i -lt 32 ]; do
    k=$(echo "$key" | cut -c$i-$((i + 1)))
    m=$(echo "$mask" | cut -c$i-$((i + 1)))
    a="$a(byte)0x$m,"
    b="$b(byte)$((0x$k ^ 0x$m)),"
    i=$((i + 2))
done
cat > build/gen/com/bunker/audio/AudioKey.java <<EOF
package com.bunker.audio;

final class AudioKey {
    private static final byte[] A = {$a};
    private static final byte[] B = {$b};

    static byte[] key() {
        byte[] key = new byte[A.length];
        for (int i = 0; i < key.length; i++) key[i] = (byte) (A[i] ^ B[i]);
        return key;
    }
}
EOF

"$BT/aapt2" compile --dir build/res -o build/res.zip
"$BT/aapt2" link -o build/base.apk -I "$JAR" --manifest AndroidManifest.xml --java build/gen build/res.zip
javac -encoding UTF-8 --release 8 -parameters -Xlint:-options -classpath "$JAR" -d build/classes src/*.java build/gen/com/bunker/audio/R.java build/gen/com/bunker/audio/AudioKey.java
"$BT/d8" --min-api 23 --lib "$JAR" --output build/dex $(find build/classes -name '*.class')
zip -qj build/base.apk build/dex/classes.dex
"$BT/zipalign" -f 4 build/base.apk build/aligned.apk
"$BT/apksigner" sign --ks debug.keystore --ks-key-alias androiddebugkey \
    --ks-pass pass:android --key-pass pass:android --out BunkerAudio.apk build/aligned.apk
echo "Built BunkerAudio.apk"
