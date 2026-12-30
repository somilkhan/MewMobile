adb devices; adb reconnect offline; sleep 5; adb devices; adb wait-for-device; adb shell uptime; adb shell dumpsys window | grep -m2 mCurrentFocus
