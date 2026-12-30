. /tmp/w/cmd/lib.sh
adb shell input tap 1200 540; sleep 1; shot r2
adb shell uiautomator dump /sdcard/u.xml >/dev/null; adb shell cat /sdcard/u.xml | grep -aoE 'text="[0-9:]{4,9}"' | head
