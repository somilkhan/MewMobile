source /tmp/w/cmd/lib.sh
adb shell dumpsys package com.mew.mobile.debug | grep -E "versionName|lastUpdateTime" | head
adb shell dumpsys activity activities | grep -m3 ResumedActivity
shot s0
texts 20
