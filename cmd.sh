. /tmp/w/cmd/lib.sh
adb shell input tap 930 2150; sleep 25; shot bb5
adb shell uiautomator dump /sdcard/u.xml >/dev/null; adb shell cat /sdcard/u.xml | grep -aoE 'text="[^"]{3,70}"[^>]*bounds="[^"]+"' | sed -E 's/ resource-id.*bounds=/ /' | head -30
adb logcat -d | grep -aiE "cs-|CloudStream|loadLinks" | tail -8
