source /tmp/w/cmd/qlib.sh
revive; echo TOP-AFTER-RESET; pp
vd(){ fg; up3; sleep 2; s $1_home; dump; if grep -q 'text="View Details"' u.xml; then tapx "View Details"; else tapx "Open details for" 0; fi; waitfor 'Cast\|Show More' 45 >/dev/null; sleep 6; s $1_details; adb shell input keyevent 4; sleep 2; }
inst 52883417501; restore; adb shell dumpsys package $P | grep -m1 versionCode
launch 4; waitfor "Home source" 45 >/dev/null; sleep 10; vd 80_ENH
adb shell am force-stop $P
inst 52940491473; adb shell dumpsys package $P | grep -m1 lastUpdateTime
launch 4; waitfor "Home source" 45 >/dev/null; sleep 10; vd 81_STUDIO; pp
setp nav.style=orb >/dev/null 2>&1; launch 4; waitfor "Home source" 45 >/dev/null; sleep 8; s 82_orb_home; tapx "Tester" || tap "Open menu"; sleep 2; s 82_orb_tap; dump; grep -o 'content-desc="[^"]*menu[^"]*"' u.xml
adb logcat -d | grep -E "FATAL EXCEPTION" -A5 | tail -8
