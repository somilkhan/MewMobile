. /tmp/w/cmd/lib.sh
cd /tmp/apks && gh run download 52646830057 -R somilkhan/MewMobile -n mew-cloudstream-full-debug -D new && ls new && adb install -r -g new/*.apk; cd /tmp/w/out/res
adb shell dumpsys package com.mew.mobile.debug | grep -m2 -E "versionName|lastUpdateTime"
adb shell am force-stop com.mew.mobile.debug
adb logcat -c
adb shell monkey -p com.mew.mobile.debug -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 12
ui cur | head -30; tapt "Profile" cur 3; ui h1 | head -40
