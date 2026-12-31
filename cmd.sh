source /tmp/w/cmd/qlib.sh
revive
for b in 52883417501:ENH 52940491473:STU; do id=${b%%:*}; n=${b##*:}
adb shell am force-stop $P; inst $id >/dev/null; restore >/dev/null 2>&1
for r in 1 2; do adb shell am force-stop $P; launch 4; waitfor "Home source" 45 >/dev/null; sleep 30; totop; sleep 5; s 87_${n}_run$r; dump; grep -c 'View Details' u.xml; done; done
