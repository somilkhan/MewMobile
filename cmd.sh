. /tmp/w/cmd/lib.sh
adb shell input keyevent 4; sleep 1
adb shell uiautomator dump /sdcard/u.xml >/dev/null; adb shell cat /sdcard/u.xml | grep -aoE '(content-desc|text)="[^"]+"[^>]*bounds="[^"]+"' | grep -aiE 'close|dismiss|pause|stop' | head
