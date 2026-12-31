source /tmp/w/cmd/lib.sh
tap "Wait"; sleep 2
adb shell ls -lt /data/anr | head -5
f=$(adb shell ls -t /data/anr | head -1 | tr -d '\r')
adb shell cat /data/anr/$f > anr.txt
grep -m1 -n "Subject\|Reason" anr.txt
awk '/^"main"/,/^$/' anr.txt | head -60
adb logcat -d -b events | grep -i am_anr | tail -3
adb logcat -d | grep -E "ANR in|Reason:|CPU usage" -A6 | head -30
