ODIR=qa_20270101/polish; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh
revive
totop; scrollto 'text="Playback"' 5; tapy "Playback"; sleep 3; s 03_playback
scrollto 'text="Mini Player"' 12; s 04_mini_setting; near 'text="Mini Player"' 3 6
