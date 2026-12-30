. /tmp/w/cmd/lib.sh
for i in 1 2 3; do adb shell input swipe 540 2000 540 700 400; sleep 1; done
shot d2; ui d2 | head -60
