. /tmp/w/cmd/lib.sh
tapx "Wait" cur 3
adb shell monkey -p com.mew.mobile.debug -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 15
ui cur >/dev/null; grep -q "Continue Without" cur.xml || { adb shell input swipe 540 1800 540 600 300; sleep 2; ui cur >/dev/null; }
tapt "Continue Without" cur 8
ui cur | head -25; shot b1
