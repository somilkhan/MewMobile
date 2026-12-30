. /tmp/w/cmd/lib.sh
adb shell input tap 1200 300; sleep 1
adb shell input tap 372 991; sleep 3; shot cc2; ui cc2 | grep -vE "^'' View" | head -30
