. /tmp/w/cmd/lib.sh
sleep 20
adb logcat -d | grep -E "CS3ExoPlayer" | grep -E "loadOnlinePlayer|playerError|STATE_READY|onPlaybackStateChanged|isPlaying" | cut -c1-260 | tail -20
ui cur | head -12; shot r148
