. /tmp/w/cmd/lib.sh
adb shell input tap 540 354; sleep 1; adb shell input text "Oppenheimer"; adb shell input keyevent 66; sleep 20
adb shell input keyevent 111; sleep 1
ui cur | grep -E "CloudStream'|Oppenheimer'" | head; shot r166
