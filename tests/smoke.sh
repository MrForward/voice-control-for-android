#!/usr/bin/env bash
set -xeuo pipefail
mkdir -p build/screens
adb shell settings put secure show_ime_with_hard_keyboard 0
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -W -n io.github.mrforward.voicecontrol/dev.voiceflow.local.MainActivity
sleep 3
dump() {
  sleep 1
  adb shell uiautomator dump /sdcard/window.xml

  adb exec-out cat /sdcard/window.xml > build/screens/window.xml
  grep -o 'text="[^"]*"' build/screens/window.xml || true
}
tap() {
  dump
  read -r x y < <(python3 - "$1" <<'PY'
import re,sys,xml.etree.ElementTree as tree
for el in tree.parse("build/screens/window.xml").iter("node"):
    if el.get("text","").lower()==sys.argv[1].lower() or (sys.argv[1]=="input" and el.get("class")=="android.widget.EditText"):
        x,y,r,b=map(int,re.findall(r'\d+',el.get("bounds")))
        print((x+r)//2,(y+b)//2)
        break
PY
)
  adb shell input tap "$x" "$y"
  sleep 1
}
# A cold boot on a busy runner can leave the launcher ANR over our app.
# Only handle that exact system dialog. Any app ANR must still fail the test.
dump
if grep -Fq "Quickstep isn't responding" build/screens/window.xml; then
  tap "Wait"
  sleep 5
  dump
fi
grep -q 'Type a command' build/screens/window.xml
adb exec-out screencap -p > build/screens/home.png
tap input
adb shell input text draft%sa%spost%sabout%sdevfest
tap Run
sleep 2
dump
grep -q "A moment from devfest" build/screens/window.xml
adb exec-out screencap -p > build/screens/draft.png
tap "Review draft"
dump
grep -qi "Choose app" build/screens/window.xml
adb exec-out screencap -p > build/screens/review.png
tap "CANCEL"
tap "Save routine"
tap input
adb shell input text festival
tap Save
dump
grep -q 'Saved festival' build/screens/window.xml
