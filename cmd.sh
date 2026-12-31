source /tmp/w/cmd/qlib.sh
revive
adb shell am force-stop $P; launch 4; waitfor "Home source" 45 >/dev/null; sleep 4
tapx "Search"; sleep 3; search "Interstellar"; sleep 15; s 90_search; texts 30
tapx "Interstellar" 0 || tap "Interstellar"; sleep 12; s 91_details; texts 45
