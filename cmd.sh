. /tmp/w/cmd/lib.sh
adb shell input tap 886 1335; sleep 12
ui cur | sed -n '30,50p'
grep -o 'text="4khdHub"' cur.xml | head -1
