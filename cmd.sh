. /tmp/w/cmd/lib.sh
adb logcat -c
adb shell input tap 167 1500; sleep 10
ui cur >/dev/null; tapt "Play Movie" cur 40
adb logcat -d | grep -E "CS3ExoPlayer" | grep -E "loadOnlinePlayer|playerError" | cut -c1-230 | head -12
adb logcat -d | grep -iE "STATE_READY|onIsPlayingChanged|isPlaying=true|Playback state 3" | head -3
ui cur | grep -iE "error|Oppenheimer" | head; shot r152
