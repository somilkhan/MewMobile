source /tmp/w/cmd/lib.sh
tapx "sub.vtt · #1"; sleep 1; adb shell input keyevent 4; sleep 12; shot sub1
adb logcat -d | grep -oE "https?://[^ \"']+\.(vtt|srt)[^ \"']*" | sed -E 's#(https?://[^/]+/[^?]{0,80}).*#\1#' | sort | uniq -c | sort -rn | head -25
adb logcat -d | grep -iE "subtitle" | grep -v resolv | tail -15 | cut -c1-300
