ODIR=qa_20270101/pr104; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh; source /tmp/w/cmd/sz.sh
revive
tq "Close"; sleep 1; tq "Go back"; sleep 3
tosearch; tq "Search" 0; sleep 1; dump; grep -q EditText u.xml || { tq "Search"; sleep 2; }; search "The Matrix"; sleep 25; s 11_search_matrix; rowcard "MoviesDrive · CloudStream"; sleep 15; s 12_details_matrix; dump; grep -o 'text="via[^"]*"\|text="Play[^"]*"\|text="Resume"' u.xml
adb logcat -c; tq "Play" 1400; sleep 12; s 13_after_play; lst 40
