. /tmp/w/cmd/lib.sh
adb shell input keyevent 4; sleep 2; adb shell input keyevent 4; sleep 2
ui cur >/dev/null; tapx "Close mini player" cur 2
tap 881 2216 3
tap 540 1640 3
tap 540 380 3
tap 540 705 3
ui cur >/dev/null; tapx "ExoPlayer" cur 2
ui cur | grep -A1 "Playback Engine"
