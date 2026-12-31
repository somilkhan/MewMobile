source /tmp/w/cmd/lib.sh
D=/tmp/w/out/studio_settings_v2; mkdir -p $D
s(){ adb exec-out screencap -p > $D/$1.png; echo "shot $1"; }
tapx "Hero banner"; sleep 3; s b_hero_compact; texts 12 | cut -c1-70
tapx "Compare with default"; sleep 2; s b_hero_compare; tapx "Compare with default"; sleep 1
adb shell input keyevent 4; sleep 2
for i in 1 2 3 4 5 6; do dump; grep -q 'Presets &amp; saved' u.xml && break; adb shell input swipe 540 1700 540 1000 400; sleep 2; done
tapx "Presets &amp; saved"; sleep 3; s c_presets; texts 30 | cut -c1-70
adb shell input swipe 540 1700 540 900 400; sleep 2; s c_presets_2; texts 30 | cut -c1-70
adb shell input keyevent 4; sleep 2
for i in 1 2 3 4 5 6; do dump; grep -q 'CloudStream' u.xml && break; adb shell input swipe 540 1700 540 1000 400; sleep 2; done
grep -o 'text="[^"]*CloudStream[^"]*"' u.xml
tap "CloudStream"; sleep 4; s d_cloudstream; texts 4
adb shell input keyevent 4; sleep 3; s d_after_system_back; texts 4
dump; grep -q 'Mew Studio' u.xml && { for i in 1 2 3 4 5 6; do dump; grep -q 'CloudStream' u.xml && break; adb shell input swipe 540 1700 540 1000 400; sleep 2; done; tap "CloudStream"; sleep 4; }
tapx "Back"; sleep 3; s d_after_toolbar_back; texts 4
