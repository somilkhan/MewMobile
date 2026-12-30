. /tmp/w/cmd/lib.sh
ui cur >/dev/null; tapx "Search" cur 3
ui cur | head -12
tapt "Search" cur 2 ; text "Breaking Bad"; adb shell input keyevent 66; sleep 8
ui cur | head -30
shot p100
