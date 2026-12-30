. /tmp/w/cmd/lib.sh
tap 980 640 2
adb logcat -c
tap 366 320 60
shot mp1
adb logcat -d | grep -E " mpv |NuvioPlayerDiag" | grep -iE "error|Opening|playing|END_FILE|403|stream" | tail -12 | cut -c1-260
adb logcat -d | grep MediaPlayerList | tail -1 | grep -o "state=[A-Z]*([0-9]), position=[0-9]*"
