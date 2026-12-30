. /tmp/w/cmd/lib.sh
adb logcat -d | grep -aE "MewMobile" | grep -aiE "autoplay|auto-play|selected|choose|pick|play" | tail -8
adb logcat -d | grep -aE "cs-load-links-(result|timeout)" | grep -ai cinestream | tail -3
