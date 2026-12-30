. /tmp/w/cmd/lib.sh
ui cur >/dev/null; tapx "Close" cur 2
for i in 1 2 3 4; do adb shell input swipe 540 700 540 2000 200; done; sleep 3
shot r176
adb logcat -d | grep -iE "coil|AsyncImage|image.*(fail|error)" | grep -v "	at " | tail -5 | cut -c1-250
