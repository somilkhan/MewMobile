. /tmp/w/cmd/lib.sh
adb shell input tap 460 2262; sleep 3
adb shell input swipe 540 1900 540 900 600; sleep 3; shot bb4
adb shell uiautomator dump /sdcard/u.xml >/dev/null; adb shell cat /sdcard/u.xml | grep -aoE 'text="[^"]{3,60}"[^>]*bounds="[^"]+"' | sed -E 's/ resource-id.*bounds=/ /' | head -30
