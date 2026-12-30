source /tmp/w/cmd/lib.sh
id=$(gh api repos/somilkhan/MewMobile/actions/runs/52859817988/artifacts --jq '.artifacts[]|select(.name|test("full-debug"))|.id' | head -1)
gh api repos/somilkhan/MewMobile/actions/artifacts/$id/zip > a.bin
if unzip -l a.bin | grep -q 'AndroidManifest.xml'; then mv a.bin app.apk; else unzip -o -q a.bin -d x; mv $(find x -name '*.apk'|head -1) app.apk; fi
adb install -r app.apk 2>&1 | tail -1; rm -rf app.apk x a.bin
adb shell dumpsys package com.mew.mobile.debug | grep -m1 lastUpdateTime
adb shell am force-stop com.mew.mobile.debug; adb logcat -c
adb shell monkey -p com.mew.mobile.debug -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
sleep 30; shot home; texts 14
tap "Search"; sleep 3; texts 20; shot search
