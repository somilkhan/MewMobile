source /tmp/w/cmd/qlib.sh
revive
adb shell am force-stop $P; inst 52946945382 | tail -2; restore >/dev/null 2>&1
for r in 1 2; do adb shell am force-stop $P; launch 4; waitfor "Home source" 45 >/dev/null; sleep 30; totop; sleep 5; s 88_FIX_run$r; dump; grep -c 'View Details' u.xml; done
setp nav.style=orb >/dev/null 2>&1; launch 4; waitfor "Home source" 45 >/dev/null; sleep 10; s 89_FIX_orb_home; texts 40 | grep -i "menu\|open"
setp nav.style=classic >/dev/null 2>&1
