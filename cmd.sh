source /tmp/w/cmd/qlib.sh
revive; fg
pp(){ dumpprefs | grep -o '"\(hero\|cards\|nav\|details\)":{[^}]*}' | tr '\n' ' '; echo; }
hp(){ hub; totop; tapx "$1"; sleep 3; s 76_hub_$1; pp; home; sleep 4; s 76_home_$1; }
hp Premiere
adb shell am force-stop $P; fg; up3; s 77_home_Premiere_after_restart; pp
hp Midnight
hub; for i in 1 2 3; do adb shell input swipe 540 1800 540 900 400; sleep 1.5; done; tapx "Reset look to default"; sleep 2; s 78_reset_dialog; texts 8; tapx "Reset"; sleep 3; s 78_after_reset; texts 6
echo AFTER-RESET; pp
home; sleep 4; s 79_home_after_reset
adb shell am force-stop $P; fg; up3; s 79_home_after_reset_restart; pp
adb logcat -d | grep -E "FATAL EXCEPTION" -A5 | tail -8
