ODIR=qa_20270101/pr104; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh; source /tmp/w/cmd/sz.sh
revive
tosearch; tq "Search" 0; sleep 1; dump; grep -q EditText u.xml || { tq "Search"; sleep 2; }; search "Inception"; sleep 25; rowcard "MoviesDrive · CloudStream"; sleep 15
adb logcat -c; tq "Start from beginning"; sleep 10; s 05_after_play; lst 45
