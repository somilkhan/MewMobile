. /tmp/w/cmd/lib.sh
adb logcat -c
adb shell input tap 1093 390; sleep 3
adb shell input keyevent 4; sleep 1
# seek to a dialog-heavy point ~ 20%
adb shell input tap 1200 400; sleep 0.4; adb shell input tap 500 865; sleep 12
shot sub2
adb logcat -d | grep -iE "subtitle|srt|vtt|text track|Cue" | grep -v MediaPlayerList | tail -15
