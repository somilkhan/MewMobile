. /tmp/w/cmd/lib.sh
ui cur >/dev/null; tapx "I have read and accept the warning" cur 2
adb shell input swipe 540 2000 540 1200 400; sleep 1
ui cur | sed -n '1,60p' | grep -iE "nsfw|hidden|extensions|18" 
ui cur >/dev/null; tapx "Extensions" cur 3
ui cur | head -40; shot r161
