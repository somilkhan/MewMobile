. /tmp/w/cmd/lib.sh
ui cur >/dev/null; tapx "Profile" cur 3
ui cur >/dev/null; tapt "Content &amp; Discovery" cur 3
ui cur >/dev/null; tapx "CloudStream / CS3" cur 4
ui cur | sed -n '4,9p'
adb shell input swipe 540 1900 540 1000 400; sleep 1
ui cur >/dev/null; tapx "Desi Repo" cur 4
for i in 1 2 3; do adb shell input swipe 540 1900 540 800 400; sleep 1; done
ui cur | grep -iE "khd|enable|Installed|switch|Checkable" -n | head -20
dump=$(grep -o 'text="4khdHub"' cur.xml); grep -o 'checkable="true" checked="[a-z]*"[^>]*bounds="[^"]*"' cur.xml | head
