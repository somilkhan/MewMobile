. /tmp/w/cmd/lib.sh
for k in 1 2 3; do adb shell input swipe 540 1900 540 700 400; sleep 1.5; done
ui cur >/dev/null; tapt "Mew Enhanced" cur 4
shot me1; ui me1 | grep -vE "^'' View" | head -40
adb shell input swipe 540 1900 540 600 400; sleep 2; shot me2; ui me2 | grep -vE "^'' View" | head -30
adb shell input swipe 540 1900 540 600 400; sleep 2; shot me3
