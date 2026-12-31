ODIR=qa_20270101/pr104; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh; source /tmp/w/cmd/sz.sh
revive
tosearch; tq "Search" 0; sleep 1; dump; grep -q EditText u.xml || { tq "Search"; sleep 2; }; search "Dune Part Two"; sleep 25; rowcard "CineStream · CloudStream"; sleep 15; s 16_details_dune; dump; grep -o 'text="via[^"]*"\|text="Play[^"]*"\|text="Resume"' u.xml
adb logcat -c; tq "Play" 1400; sleep 45; s 17_dune_streams; lst 50; mp
