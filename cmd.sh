. /tmp/w/cmd/lib.sh
tap 198 2216 3
adb logcat -c
tap 906 470 30
shot m1
adb logcat -d | grep -iE "mpv" | grep -iE "url|error|fail|open|http|format|playing|loadfile" | tail -15 | cut -c1-300
adb logcat -d | grep MediaPlayerList | tail -1 | grep -o "state=[A-Z]*([0-9]), position=[0-9]*"
