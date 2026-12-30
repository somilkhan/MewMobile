. /tmp/w/cmd/lib.sh
sleep 40; shot bb6
adb shell uiautomator dump /sdcard/u.xml >/dev/null; adb shell cat /sdcard/u.xml | grep -aoE 'text="[^"]{3,70}"[^>]*bounds="[^"]+"' | sed -E 's/ resource-id.*bounds=/ /' | head -30
adb logcat -d | grep -aE "MewMobile|NuvioPlayer" | grep -aiE "stream|link|play|source" | tail -12
