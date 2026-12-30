adb logcat -c
adb shell input tap 1200 400; sleep 0.4; adb shell input tap 1200 865; sleep 8
adb logcat -d | grep "sendMediaUpdate" | tail -2 | grep -o "position=[0-9]*, buffered position=[0-9]*"
adb exec-out screencap -p > k1.png
