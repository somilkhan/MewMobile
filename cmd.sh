source /tmp/w/cmd/lib.sh
adb shell input swipe 540 1000 540 1500 600; sleep 2; texts 20 | cut -c1-60
