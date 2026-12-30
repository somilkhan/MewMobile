. /tmp/w/cmd/lib.sh
ui cur >/dev/null; tapx "Clear query" cur 1
adb shell input text "FourK"; sleep 3
ui cur | sed -n '10,20p'
