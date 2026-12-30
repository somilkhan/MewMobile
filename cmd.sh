. /tmp/w/cmd/lib.sh
shot pl3; ui pl3 | grep -vE "^'' View" | head -30
adb logcat -d | grep -aiE "cs-links|link summary|loadLinks|ExtractorLink|player.*(error|ready|state)|PlaybackException|mpv" | tail -15
