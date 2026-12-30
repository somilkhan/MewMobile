. /tmp/w/cmd/lib.sh
sleep 40; shot pl2; ui pl2 | grep -vE "^'' View" | head -30
adb logcat -d | grep -iE "loadLinks|link summary|cs-links|player|ExoPlayer|mpv" | tail -15
