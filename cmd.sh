. /tmp/w/cmd/lib.sh
for i in $(seq 1 12); do adb shell input swipe 540 2000 540 400 200; done; sleep 2
ui cur | tail -15; shot r172
