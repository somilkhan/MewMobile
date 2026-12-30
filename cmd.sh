id=$(gh api repos/somilkhan/MewMobile/actions/runs/52857083505/artifacts --jq '.artifacts[0].id')
gh api repos/somilkhan/MewMobile/actions/artifacts/$id/zip > a.bin; file a.bin; ls -la a.bin
if unzip -l a.bin | grep -q 'AndroidManifest.xml'; then mv a.bin app.apk; else unzip -o -q a.bin -d x; mv $(find x -name '*.apk'|head -1) app.apk; fi
adb install -r -d app.apk 2>&1 | tail -2; rm -rf app.apk x a.bin
adb shell dumpsys package com.mew.mobile.debug | grep -m2 -E "versionName|lastUpdateTime"
adb shell am force-stop com.mew.mobile.debug; adb logcat -c
adb shell monkey -p com.mew.mobile.debug -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
sleep 30; adb exec-out screencap -p > home.png
adb shell uiautomator dump /sdcard/u.xml >/dev/null; adb pull /sdcard/u.xml u.xml >/dev/null
grep -o 'text="[^"]*"\|content-desc="[^"]*"' u.xml | grep -v '""' | head -12
