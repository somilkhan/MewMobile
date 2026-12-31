ODIR=qa_20270101/pr104; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh; source /tmp/w/cmd/sz.sh
revive
KEY=enhanced_settings_payload_1 setp cloudStreamAutoPlayEnabled=false; adb shell cat $F | grep -o 'cloudStreamAutoPlayEnabled[^,]*'
launch 4; waitfor "Home source" 50 >/dev/null; sleep 5
tosearch; tq "Search" 0; sleep 1; dump; grep -q EditText u.xml || { tq "Search"; sleep 2; }; search "Dune Part Two"; sleep 25; rowcard "CineStream · CloudStream"; sleep 15
adb logcat -c; tq "Play" 1400; sleep 40; s 19_streams_cs_route; lst 60; mp
