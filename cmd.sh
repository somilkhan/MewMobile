source /tmp/w/cmd/lib.sh
D=/tmp/w/out/studio_settings; mkdir -p $D
s(){ adb exec-out screencap -p > $D/$1.png; echo "shot $1"; }
tapx "Profile"; sleep 2; for i in 1 2 3 4; do adb shell input swipe 540 1900 540 800 400; sleep 1; done
tapx "Mew Studio"; sleep 3; adb shell input swipe 540 1900 540 1100 600; sleep 2; texts 40 | cut -c1-60
