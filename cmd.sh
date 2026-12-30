adb devices; adb reconnect offline; sleep 8; adb devices; timeout 120 adb wait-for-device; adb devices; adb shell uptime; ps aux | grep -c qemu; free -m | head -2
