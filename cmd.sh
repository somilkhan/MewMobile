. /tmp/w/cmd/lib.sh
ui cur >/dev/null; tapx "Cancel" cur 2; ui cur >/dev/null
grep -o 'text="https[^"]*"' cur.xml
adb logcat -d | grep -iE "cloudstream|repo|404" | tail -20
