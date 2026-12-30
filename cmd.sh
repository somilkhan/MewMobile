. /tmp/w/cmd/lib.sh
ui e4 | head -8
adb logcat -d | grep -vE "	at |MediaPlayerList|AudioMediaPlayer" | grep -iE "CloudStream|Stream|Mew" | cut -c1-400 | tail -120
