#!/usr/bin/env bash
set -euo pipefail
mkdir -p build/screens
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -W -n io.github.mrforward.voicecontrol/dev.voiceflow.local.MainActivity
sleep 3
adb exec-out screencap -p > build/screens/home.png
dump() {
  adb shell uiautomator dump /sdcard/window.xml >/dev/null
  adb exec-out cat /sdcard/window.xml > build/screens/window.xml
}
tap() {
  dump
  read -r x y < <(python3 - "$1" <<'PY'
import re,sys,xml.etree.ElementTree as tree
for el in tree.parse("build/screens/window.xml").iter("node"):
    if el.get("text")==sys.argv[1] or (sys.argv[1]=="input" and el.get("class")=="android.widget.EditText"):
        x,y,r,b=map(int,re.findall(r'\d+',el.get("bounds")))
        print((x+r)//2,(y+b)//2)
        break
PY
)
  adb shell input tap "$x" "$y"
  sleep 1
}
tap input
adb shell input text draft%sa%spost%sabout%sDevFest
adb shell input keyevent 66
sleep 2
dump
grep -q "A moment from DevFest" build/screens/window.xml
adb exec-out screencap -p > build/screens/draft.png
tap "Review draft"
dump
grep -q "Choose app" build/screens/window.xml
adb exec-out screencap -p > build/screens/review.png
tap Cancel
tap "Save routine"
tap input
adb shell input text Festival
tap Save
dump
grep -q 'Saved Festival' build/screens/window.xml
