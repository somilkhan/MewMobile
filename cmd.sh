. /tmp/w/cmd/lib.sh
tap 460 851 3
ui s2 | grep -E "episodes|S2 E" | head
adb logcat -c
tap 968 1400 5
shot e1; ui e1 | head -40
