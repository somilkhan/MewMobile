adb shell "grep -l -i 'orb' /data/data/com.mew.mobile.debug/shared_prefs/*.xml"
adb shell "grep -h -i 'studio\|hero\|nav_\|card' /data/data/com.mew.mobile.debug/shared_prefs/*.xml" | cut -c1-200 | head -60
