. /tmp/w/cmd/lib.sh
adb logcat -c
adb shell input tap 540 1614; sleep 45
ui cur | head -40; shot r137
adb logcat -d | grep -iE "khd|hubcloud|hubdrive|Extractor|cs-links|loadLinks|ExtractorLink" | grep -v "	at " | tail -40 | cut -c1-330
