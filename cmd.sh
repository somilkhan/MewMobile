. /tmp/w/cmd/lib.sh
ui cur >/dev/null; tapt "Install and enable all" cur 45
ui cur | grep -vE "^'' View" | grep -iE "install|enabled|on|error|fail" | head -30; shot f2
