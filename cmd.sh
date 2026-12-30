. /tmp/w/cmd/lib.sh
adb shell input keyevent 4; sleep 3; shot bk1
adb shell input keyevent 4; sleep 4; shot bk2
ui cur >/dev/null; grep -aoE 'text="[^"]{2,40}"' /tmp/w/ui_cur.xml 2>/dev/null | head -30
