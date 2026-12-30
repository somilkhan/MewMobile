. /tmp/w/cmd/lib.sh
adb shell input keyevent 4; sleep 3
adb shell uiautomator dump /sdcard/u.xml >/dev/null; b=$(adb shell cat /sdcard/u.xml | grep -aoE 'content-desc="Close mini player"[^>]*bounds="[^"]+"' | grep -oE '\[[0-9]+,[0-9]+\]' | head -1 | tr -d '[]'); [ -n "$b" ] && adb shell input tap ${b%,*} ${b#*,}; sleep 1
adb shell input tap 420 2215; sleep 3
adb shell input tap 400 350; sleep 1
adb shell input keyevent KEYCODE_MOVE_END; for i in $(seq 1 12); do adb shell input keyevent 67; done
adb shell input text "Breaking"; sleep 2; adb shell input text "%sBad"; sleep 1; adb shell input keyevent 66
sleep 25; shot bb1
adb shell uiautomator dump /sdcard/u.xml >/dev/null; adb shell cat /sdcard/u.xml | grep -aoE 'text="[^"]{3,40}"[^>]*bounds="[^"]+"' | grep -ai -E "breaking|CloudStream" | head -20
