. /tmp/w/cmd/lib.sh
adb shell input tap 922 1229; sleep 3
ui cur | grep -iE "4khd|enabled|Installed" | head
grep -o 'checkable="true" checked="[a-z]*"[^>]*bounds="\[854,1166\]' cur.xml
