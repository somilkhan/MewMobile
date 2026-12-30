cd /tmp; rm -rf n3; gh run download 52651679172 -R somilkhan/MewMobile -D n3 2>&1 | tail -2
A=$(find n3 -name '*.apk' | head -1); echo $A; sha256sum $A
adb shell am force-stop com.mew.mobile.debug
adb install -r -g "$A" 2>&1 | tail -1
adb shell dumpsys package com.mew.mobile.debug | grep -E "lastUpdateTime|versionName" | head -2
