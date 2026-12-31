source /tmp/w/cmd/qlib.sh
revive
hp(){ hub; for i in 1 2 3 4; do adb shell input swipe 540 900 540 1900 200; sleep 0.4; done; sleep 1; tapx "$1"; sleep 3; s 70_hub_$1; dumpprefs | grep -o '"\(hero\|cards\|nav\|details\|rows\)":{[^}]*}' | tr '\n' ' '; echo; home; sleep 4; s 70_home_$1; }
hp Premiere
adb shell am force-stop $P; launch 4; waitfor "Home source" 45 >/dev/null; sleep 8; up3; s 71_home_Premiere_after_restart; dumpprefs | grep -o '"\(hero\|cards\|nav\|details\)":{[^}]*}' | tr '\n' ' '; echo
hp Glass
hp Midnight
hub; for i in 1 2 3; do adb shell input swipe 540 1800 540 900 400; sleep 1.5; done; tapx "Reset look to default"; sleep 2; s 72_reset_dialog; texts 8; tapx "Reset"; sleep 3; s 73_after_reset; texts 6
echo AFTER-RESET; dumpprefs | head -c 400; echo
home; sleep 4; s 74_home_after_reset
adb shell am force-stop $P; launch 4; waitfor "Home source" 45 >/dev/null; sleep 8; up3; s 75_home_after_reset_restart
adb logcat -d | grep -E "FATAL EXCEPTION" -A5 | tail -8
