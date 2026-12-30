. /tmp/w/cmd/lib.sh
sleep 20
shot mp3
adb logcat -d | grep -E "NuvioPlayerDiag" | tail -6 | cut -c1-260
adb logcat -d | grep -E " mpv " | grep -iE "error|stream|http" | grep -v property | tail -8 | cut -c1-260
