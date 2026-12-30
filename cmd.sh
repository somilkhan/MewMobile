set -x
gh run download 52857083505 -R somilkhan/MewMobile -D apk >/dev/null 2>&1 || echo DLFAIL
f=$(find apk -name '*.apk' | head -1); ls -la $f
adb install -r -d $f
adb shell dumpsys package com.mew.mobile.debug | grep -m2 -E "versionName|lastUpdateTime"
rm -rf apk
adb shell am force-stop com.mew.mobile.debug; adb logcat -c
adb shell monkey -p com.mew.mobile.debug -c android.intent.category.LAUNCHER 1 >/dev/null
sleep 25; adb exec-out screencap -p > home.png
adb shell uiautomator dump /sdcard/u.xml >/dev/null; adb pull /sdcard/u.xml u.xml >/dev/null
grep -o 'text="[^"]*"\|content-desc="[^"]*"' u.xml | grep -v '""' | head -60
