ODIR=qa_20270101/pr104; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh; source /tmp/w/cmd/sz.sh
revive; geom
adb shell am force-stop $P; inst 53044177105
adb shell dumpsys package $P | grep -m2 "versionName\|lastUpdateTime"
adb logcat -c; launch 4; waitfor "Home source" 60; sleep 10; s 01_home; texts 30
for i in 1 2 3 4; do up; done; s 01b_home_scrolled; dump; grep -o 'text="[^"]*"' u.xml | grep -v '""' | head -30
dn; tq "Search"; sleep 2; dump; grep -q EditText u.xml || { tq "Search" 0; sleep 2; }; search "Inception"; sleep 25; s 02_search; dump; grep -o 'text="[^"]*· [^"]*"' u.xml
rowcard "MoviesDrive · CloudStream"; sleep 20; s 03_details; lst 30
adb logcat -d | grep -c "FATAL EXCEPTION"
