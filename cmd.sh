. /tmp/w/cmd/lib.sh
tap 540 690 2; text "Kid"; adb shell input keyevent 111; sleep 2
ui cur | grep -iE "save|create|done|Kid" | head
tapt "Save" cur 4 || true
ui cur | grep -iE "save|create|done|Kid|Who" | head
