. /tmp/w/cmd/lib.sh
ui cur >/dev/null; tapx "Repositories" cur 2
adb shell input swipe 540 1900 540 1100 400; sleep 1
adb shell input tap 906 2059; sleep 3
ui cur | grep -E "CXXX'|extensions ·"
ui cur >/dev/null; tapx "Extensions" cur 2
for i in 1 2 3 4 5 6 7 8; do ui cur | grep -iE "hidden|NSFW|Change'"; adb shell input swipe 540 2000 540 600 300; sleep 1; done | sort -u
