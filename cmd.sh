. /tmp/w/cmd/lib.sh
tap 980 640 2
tap 366 470 8
for i in 1 2 3; do adb shell input swipe 540 2000 540 700 400; sleep 1; done
ui cur | grep -E "Season|S2 E|S1 E|episodes|Play"
