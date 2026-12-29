#!/usr/bin/env bash
# Standalone emulator fixture, independent of the production build and signing key.
set -euo pipefail
cd "$(dirname "$0")"
sdk="${ANDROID_HOME:?Set ANDROID_HOME to the Android SDK root}"
export PATH="$JAVA_HOME/bin:$sdk/build-tools/35.0.0:$PATH"
platform="$sdk/platforms/android-35/android.jar"
mkdir -p build/classes
javac --release 17 -cp "$platform" -d build/classes Capture.java Speech.java Verify.java Page.java Navigation.java
d8 --min-api 28 --lib "$platform" --output build build/classes/dev/fixture/camera/*.class
aapt package -f -M AndroidManifest.xml -I "$platform" -F build/raw.apk
cd build
aapt add raw.apk classes.dex
zipalign -f 4 raw.apk aligned.apk
if [[ ! -f fixture.jks ]]; then
    keytool -genkeypair -keystore fixture.jks -storepass android -keypass android \
        -alias fixture -keyalg RSA -keysize 2048 -validity 365 -dname "CN=Emulator Fixture"
fi
apksigner sign --ks fixture.jks --ks-pass pass:android --out camera.apk aligned.apk
apksigner verify camera.apk
