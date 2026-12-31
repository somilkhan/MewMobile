ODIR=qa_20270101/pr104; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh; source /tmp/w/cmd/sz.sh
revive
tq "Close sheet"; sleep 1
toprof; findup 'text="Playback"' 6; tq "Playback" 300; sleep 3; tq "Stream selection" 300; sleep 3; tq "Preferences" 300; sleep 3; s 25_smart_prefs
findup 'Quality profile' 5; s 25b_smart_prefs_q; lst 50 | grep -iv "^'' ''"
