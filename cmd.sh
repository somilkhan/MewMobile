. /tmp/w/cmd/lib.sh
adb logcat -c
ui cur >/dev/null; tapt "Install and enable all" cur 45
ui cur >/dev/null; grep -oE 'text="[0-9]+ (enabled|disabled|not downloaded)"|text="[^"]*(failed|error|Error)[^"]*"' cur.xml
adb shell input swipe 540 700 540 2000 300; sleep 2; ui l1 | head -20
adb logcat -d | grep -E "CloudStreamDex|CloudStreamRepo|AndroidRuntime|FATAL" | grep -vE "^\s*$" | tail -40 | cut -c1-300
