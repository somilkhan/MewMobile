ODIR=job3_1.1.0; source /tmp/w/cmd/qlib.sh
revive; fg
hp(){ hub; totop; tapx "$1"; sleep 3; s 05_hub_$1; pp; home; sleep 4; s 05_home_$1; }
hp Premiere
adb shell am force-stop $P; fg; up3; s 06_home_Premiere_after_restart; pp
hub; for i in 1 2 3; do adb shell input swipe 540 1800 540 900 400; sleep 1.5; done; tapx "Reset look to default"; sleep 2; s 07_reset_dialog; tapx "Reset"; sleep 3; echo AFTER-RESET; pp
adb shell am force-stop $P; launch 4; waitfor "Home source" 60 >/dev/null; sleep 20; totop; sleep 3; s 08_home_after_reset_restart; dump; grep -c 'View Details' u.xml
adb logcat -d | grep -c "FATAL EXCEPTION"
