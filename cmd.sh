. /tmp/w/cmd/lib.sh
adb shell input tap 540 354; sleep 1; adb shell input text "Oppenheimer"; adb shell input keyevent 66; sleep 10
adb shell input keyevent 111; sleep 1
ui cur | head -30; shot r127
