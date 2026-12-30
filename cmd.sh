. /tmp/w/cmd/lib.sh
sleep 60
shot mp2; ui mp2 | head -12
adb logcat -d | grep -E " mpv |NuvioPlayerDiag" | grep -iE "error|END_FILE|403|Opening|file-loaded|playback-restart" | tail -12 | cut -c1-260
adb logcat -d | grep MediaPlayerList | tail -1 | grep -o "state=[A-Z]*([0-9]), position=[0-9]*"
