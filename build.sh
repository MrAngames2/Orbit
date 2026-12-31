#!/bin/bash
set -eu
cd "$(dirname "$0")"
base=$HOME/.local/opt/skyphone-build
export JAVA_HOME=${JAVA_HOME:-$base/jdk/usr/lib/jvm/java-21-openjdk}
sdk=${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$base/sdk}}
export PATH="$JAVA_HOME/bin:$sdk/build-tools/36.0.0:$PATH"
jarpath="$sdk/platforms/android-36/android.jar"
store="${ORBIT_DEBUG_STORE:-$HOME/.android/debug.keystore}"
if [[ ! -f "$store" ]]; then
 mkdir -p "$(dirname "$store")"
 keytool -genkeypair -keystore "$store" -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 -storepass android -keypass android -dname "CN=Android Debug,O=Android,C=US"
fi
mkdir -p build/native
aapt2 compile --dir res -o build/res.zip
aapt2 link --java build build/res.zip -A assets -I "$jarpath" --manifest AndroidManifest.xml -o build/base.apk
javac -J-Xmx256m --release 8 -cp "$jarpath" -d build/native build/dev/orbit/home/R.java Main.java Listener.java Control.java KeyProvider.java Gallery.java WallRemoval.java IconPalette.java WallSync.java PaletteProvider.java Home.java Studio.java Cards.java Panels.java Dashboard.java QuickPanel.java
d8 -JXmx256m --min-api 29 --output build build/native/dev/orbit/home/*.class
python3 -c 'import zipfile; zipfile.ZipFile("build/base.apk","a").write("build/classes.dex","classes.dex")'
zipalign -f 4 build/base.apk build/aligned.apk
apksigner sign --ks "$store" --ks-pass pass:android --out build/signed.apk build/aligned.apk
apksigner verify build/signed.apk
mv build/signed.apk Orbit.apk
