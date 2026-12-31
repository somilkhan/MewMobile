source /tmp/w/cmd/lib.sh
D=/tmp/w/out/studio_settings; mkdir -p $D
s(){ adb exec-out screencap -p > $D/$1.png; echo "shot $1"; }
tapx "Collapse preview"; sleep 2; s 11_preview_collapsed; dump; grep -o 'content-desc="[A-Za-z]* preview"' u.xml
tapx "Expand preview"; sleep 2; s 11_preview_expanded; dump; grep -o 'content-desc="[A-Za-z]* preview"' u.xml
adb shell settings put system font_scale 1.3; sleep 3; adb shell input keyevent 4; sleep 2; s 12_hub_fontscale13; adb shell input swipe 540 900 540 1900 400; sleep 1; adb shell input swipe 540 900 540 1900 400; sleep 2; s 12_hub_fontscale13_top
adb shell settings put system font_scale 1.0
