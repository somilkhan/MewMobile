. /tmp/w/cmd/lib.sh
ui cur >/dev/null; tapx "Close app" cur 3
adb shell am start -n com.mew.mobile.debug/$(adb shell cmd package resolve-activity --brief com.mew.mobile.debug | tail -1 | cut -d/ -f2 | tr -d '\r') ; sleep 15
ui cur >/dev/null; grep -q "Continue Without" cur.xml || { adb shell input swipe 540 1800 540 600 300; sleep 2; ui cur >/dev/null; }
tapt "Continue Without" cur 8
ui cur | head -25; shot b1
