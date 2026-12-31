source /tmp/w/cmd/lib.sh
D=/tmp/w/out/studio_settings; mkdir -p $D
s(){ adb exec-out screencap -p > $D/$1.png; echo "shot $1"; }
tapx "Reset this page"; sleep 2; texts 6 | cut -c1-60; dump; grep -q 'text="Reset"' u.xml && tapx "Reset"; sleep 1
adb shell input keyevent 4; sleep 2
for i in 1 2 3; do dump; grep -q 'Typography' u.xml && break; adb shell input swipe 540 1700 540 1000 400; sleep 2; done
tapx "Typography"; sleep 3; s 07_typography; texts 10 | cut -c1-60; adb shell input swipe 540 1700 540 900 400; sleep 1; s 07_typography_2; adb shell input keyevent 4; sleep 2
dump; grep -q 'Effects' u.xml || { adb shell input swipe 540 1700 540 1100 400; sleep 2; }
tapx "Effects"; sleep 3; s 07_effects; texts 10 | cut -c1-60; adb shell input swipe 540 1700 540 900 400; sleep 1; s 07_effects_2; adb shell input keyevent 4; sleep 2
texts 40 | cut -c1-60
