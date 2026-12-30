. /tmp/w/cmd/lib.sh
ui cur >/dev/null; tapt "CloudStream extensions" cur 4
ui cur | grep -vE "^'' View" | head -40; shot c1
