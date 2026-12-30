. /tmp/w/cmd/lib.sh
sleep 45
shot m3; ui m3 | head -12
adb logcat -d | grep -iE "mpv" | tail -30 | cut -c1-300
adb logcat -d | grep MediaPlayerList | tail -1 | grep -o "state=[A-Z]*([0-9]), position=[0-9]*"
