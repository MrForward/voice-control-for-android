#!/usr/bin/env bash
# Run only on an isolated CI emulator with no personal apps or data.
set -euo pipefail
[[ "${GITHUB_ACTIONS:-}" == true && "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" == 1 ]]
mkdir -p build/screens
service=io.github.mrforward.voicecontrol/dev.voiceflow.local.ScreenService
trap 'adb exec-out screencap -p > build/screens/navigation.png; adb logcat -b crash -d > build/screens/crashes.txt; adb shell settings delete secure enabled_accessibility_services' EXIT
adb shell am force-stop io.github.mrforward.voicecontrol
adb install -r tests/camera/build/camera.apk
adb shell settings put secure enabled_accessibility_services "$service"
adb shell settings put secure accessibility_enabled 1
sleep 3
adb shell am instrument -w dev.fixture.camera/.Navigation | tee build/screens/navigation.txt
grep -q 'PASS cross-app navigation' build/screens/navigation.txt
