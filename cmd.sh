. /tmp/w/cmd/lib.sh
adb shell input tap 980 640; sleep 2; shot cl1
adb shell input keyevent 4; sleep 1
adb shell uiautomator dump /sdcard/u.xml >/dev/null; adb shell cat /sdcard/u.xml | grep -aoE 'content-desc="Home"[^>]*bounds="[^"]+"|text="Home"[^>]*bounds="[^"]+"' | head -3
