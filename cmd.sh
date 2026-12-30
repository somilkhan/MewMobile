. /tmp/w/cmd/lib.sh
adb logcat -c
ui cur >/dev/null; tapx "Install" cur 15
ui cur | grep -iE "4khd|install|enable|fail|error|verif" | head
adb logcat -d | grep -iE "CloudStream|4khd|Plugin" | grep -viE "AppsFilter" | tail -25
