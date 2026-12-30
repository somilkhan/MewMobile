. /tmp/w/cmd/lib.sh
adb shell input tap 868 1700; sleep 20; shot bb2
adb shell input swipe 540 1800 540 800 600; sleep 3; shot bb3
adb shell uiautomator dump /sdcard/u.xml >/dev/null; adb shell cat /sdcard/u.xml | grep -aoE 'text="[^"]{3,50}"[^>]*bounds="[^"]+"' | sed -E 's/ resource-id.*bounds=/ /' | head -40
