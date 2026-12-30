. /tmp/w/cmd/lib.sh
for i in 1 2 3; do adb shell input swipe 540 900 540 1700 400; sleep 1; done; sleep 2
adb shell input tap 360 1950; sleep 8; shot r1
adb shell uiautomator dump /sdcard/u.xml >/dev/null; adb shell cat /sdcard/u.xml | grep -aoE '(text|content-desc)="[^"]{2,40}"' | sort -u | head -30
