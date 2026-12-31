source /tmp/w/cmd/lib.sh
D=/tmp/w/out/studio_settings; mkdir -p $D
s(){ adb exec-out screencap -p > $D/$1.png; echo "shot $1"; }
adb shell input swipe 540 1000 540 1500 600; sleep 2; texts 30 | cut -c1-60
dump; grep -q 'Typography' u.xml && { tapx "Typography"; sleep 3; s 07_typography; adb shell input swipe 540 1700 540 900 400; sleep 1; s 07_typography_2; adb shell input keyevent 4; sleep 2; }
dump; grep -q 'Effects' u.xml && { tapx "Effects"; sleep 3; s 07_effects; adb shell input swipe 540 1700 540 900 400; sleep 1; s 07_effects_2; adb shell input keyevent 4; sleep 2; }
texts 6 | cut -c1-50
