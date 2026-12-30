. /tmp/w/cmd/lib.sh
ui cur >/dev/null; tapx "Got it" cur 2
adb shell input tap 1200 540; sleep 1.5
shot pc1; ui pc1 | grep -vE "^'' View" | head -40
