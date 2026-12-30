. /tmp/w/cmd/lib.sh
shot e3; ui e3 | head -30
adb logcat -d | grep -E "CloudStream|Streams" | grep -vE "^\S+ \S+ +[0-9]+ +[0-9]+ W \S+: +at |load timing|search api" | tail -60 | cut -c1-330
