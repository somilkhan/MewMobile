source /tmp/w/cmd/lib.sh
D=/tmp/w/out/studio_settings_v2
s(){ adb exec-out screencap -p > $D/$1.png; echo "shot $1"; }
adb shell wm density 480; sleep 4
for i in 1 2 3 4 5 6; do adb shell input swipe 540 900 540 1900 300; sleep 1; done
sleep 2; s e_hub_360dp_top; adb shell input swipe 540 1700 540 1000 400; sleep 2; s e_hub_360dp_2
adb shell wm density reset; sleep 3; texts 3
