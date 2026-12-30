. /tmp/w/cmd/lib.sh
sleep 2; shot h1
for i in 1 2 3; do adb shell input swipe 540 1700 540 900 500; sleep 2; done; shot h2
adb shell uiautomator dump /sdcard/u.xml >/dev/null; adb shell cat /sdcard/u.xml | grep -aoE 'text="[^"]{3,40}"' | sort -u | head -40
