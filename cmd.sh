. /tmp/w/cmd/lib.sh
ui cur >/dev/null; tapt "I have read and accept" cur 2
ui cur >/dev/null; tapx "Extensions" cur 3
ui cur | grep -vE "^'' View" | head -50; shot f1
