source /tmp/w/cmd/lib.sh
D=/tmp/w/out/studio_settings; mkdir -p $D
s(){ adb exec-out screencap -p > $D/$1.png; echo "shot $1"; }
tapx "Mew Studio"; sleep 4; s 02_hub_top; texts 40 | cut -c1-80
for i in 1 2 3 4 5; do adb shell input swipe 540 1900 540 900 500; sleep 2; s 02_hub_scroll$i; done
texts 40 | cut -c1-80
