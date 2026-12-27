#!/bin/sh
# Builds android/EazyLife3D.apk on Ubuntu. Needs:
# apt-get install aapt apksigner zipalign dalvik-exchange android-sdk-platform-23 openjdk-17-jdk-headless
set -e
cd "$(dirname "$0")"
JAR=$(ls /usr/lib/android-sdk/platforms/*/android.jar | head -1)
rm -rf build && mkdir -p build/classes build/assets
cp ../index.html ../crop.html build/assets/
javac -nowarn -source 8 -target 8 -bootclasspath "$JAR" -d build/classes src/com/eazylife/capture/*.java
dalvik-exchange --dex --min-sdk-version=29 --output=build/classes.dex build/classes
aapt package -f -M AndroidManifest.xml -S res -A build/assets -I "$JAR" -F build/app.apk
(cd build && aapt add app.apk classes.dex >/dev/null)
zipalign -f 4 build/app.apk build/aligned.apk
# keep this key: updates only install over an app signed with the same one
[ -f debug.keystore ] || keytool -genkeypair -keystore debug.keystore -storepass android -keypass android \
  -alias key -keyalg RSA -keysize 2048 -validity 10000 -dname CN=EazyLife
apksigner sign --ks debug.keystore --ks-pass pass:android --out EazyLife3D.apk build/aligned.apk
rm -rf build EazyLife3D.apk.idsig
