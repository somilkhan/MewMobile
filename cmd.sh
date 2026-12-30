. /tmp/w/cmd/lib.sh
tap 975 191 2
adb shell input text "Inception"; sleep 1; adb shell input keyevent 66; sleep 20
shot sr1; ui sr1 | grep -vE "^'' View" | head -30
