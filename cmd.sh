. /tmp/w/cmd/lib.sh
adb logcat -c
adb shell input tap 207 1650; sleep 8
ui cur | grep -E "via|Play'" | head -3
ui cur >/dev/null; tapx "Play" cur 60
adb logcat -d | grep -E "cs-load-links-(result|summary)" | cut -c1-1500
adb logcat -d | grep -E "NuvioPlayerDiag" | grep -E "prepare begin|state=READY|error attempt|Response code" | cut -c1-260 | head -12
adb logcat -d | grep -E "Response code: [0-9]+" | grep -oE "Response code: [0-9]+" | sort | uniq -c
ui cur | head -15; shot r167
