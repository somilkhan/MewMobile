. /tmp/w/cmd/lib.sh
adb shell input swipe 540 600 540 2000 300; sleep 1; adb shell input swipe 540 600 540 2000 300; sleep 1.5
ui cur >/dev/null; tapx "Hero banner" cur 4
shot hero1; ui hero1 | grep -vE "^'' View" | head -45
adb shell input swipe 540 1900 540 700 400; sleep 2; shot hero2; ui hero2 | grep -vE "^'' View" | head -30
