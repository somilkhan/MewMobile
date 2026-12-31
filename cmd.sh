adb get-state; adb shell pm list packages | grep mew; adb shell dumpsys package com.mew.mobile.debug | grep -m2 -i "versionName\|lastUpdateTime"; date -u
