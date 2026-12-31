source /tmp/w/cmd/lib.sh
D=/tmp/w/out/studio_settings; mkdir -p $D
s(){ adb exec-out screencap -p > $D/$1.png; echo "shot $1"; }
for i in 1 2 3 4; do adb shell input swipe 540 1900 540 800 500; sleep 2; done
s 01_settings_root_bottom; texts 40 | cut -c1-80
