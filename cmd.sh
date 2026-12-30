. /tmp/w/cmd/lib.sh
adb shell input tap 167 760; sleep 8
ui cur | grep -iE "play|movie|source" | head
ui cur >/dev/null; tapt "Play Movie" cur 25 || tapx "Play" cur 25
ui cur | head -60; shot r147
adb logcat -d | grep -iE "4Khdhub|hubcloud" | grep -v "	at " | tail -10 | cut -c1-250
