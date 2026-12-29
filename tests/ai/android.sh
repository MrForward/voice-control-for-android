#!/usr/bin/env bash
set -euo pipefail
python3 tests/ai/server.py &
pid=$!
trap 'kill "$pid" 2>/dev/null || true; adb reverse --remove tcp:8443 || true' EXIT
curl -fsS --retry 10 --retry-connrefused --retry-delay 1 --cacert app/build/generated/aiFixture/res/raw/fixture_ca.pem https://localhost:8443/health
python3 tests/ai/check.py
adb reverse tcp:8443 tcp:8443
adb shell am force-stop io.github.mrforward.voicecontrol
adb install -r tests/camera/build/camera.apk
adb shell am instrument -e ai true -w dev.fixture.camera/.Navigation | tee build/screens/ai.txt
grep -q "PASS AI provider" build/screens/ai.txt
