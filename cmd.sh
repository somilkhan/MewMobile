. /tmp/w/cmd/lib.sh
adb shell input swipe 540 1900 540 1100 400; sleep 1
ui cur | sed -n '1,60p' | grep -vE "^'' View" | head -40; shot r169
