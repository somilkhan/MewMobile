source /tmp/w/cmd/lib.sh
D=/tmp/w/out/studio_settings_v2; mkdir -p $D
s(){ adb exec-out screencap -p > $D/$1.png; echo "shot $1"; }
hub(){ tapx "Profile"; sleep 2; for i in 1 2 3 4; do adb shell input swipe 540 1900 540 800 400; sleep 1; done; tapx "Mew Studio"; sleep 3; }
down(){ for i in 1 2 3 4 5 6 7; do dump; grep -q "$1" u.xml && return; adb shell input swipe 540 1700 540 1100 400; sleep 2; done; }
hub; down 'Presets &amp; saved looks'; tap 'Presets &amp; saved looks'; sleep 3; s c_presets; texts 25 | cut -c1-70
adb shell input swipe 540 1700 540 900 400; sleep 2; s c_presets_2; texts 25 | cut -c1-70
adb shell input keyevent 4; sleep 3; texts 3
down 'CloudStream / CS3'; tap 'CloudStream / CS3'; sleep 4; s d_cloudstream; texts 5
adb shell input keyevent 4; sleep 3; s d_after_system_back; texts 5
dump; grep -q 'CloudStream / CS3' u.xml || down 'CloudStream / CS3'; tap 'CloudStream / CS3'; sleep 4; texts 3
tapx "Back"; sleep 3; s d_after_toolbar_back; texts 5
