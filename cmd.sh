. /tmp/w/cmd/lib.sh
sleep 45; shot bb7
adb shell uiautomator dump /sdcard/u.xml >/dev/null; adb shell cat /sdcard/u.xml | grep -aoE 'text="[^"]{3,70}"[^>]*bounds="[^"]+"' | sed -E 's/ resource-id.*bounds=/ /' | head -20
adb logcat -d | grep -aE "MewMobile|NuvioPlayer|AutoPlay|autoplay" | grep -aivE "timeout-config" | tail -10
