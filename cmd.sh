ODIR=qa_20270101/polish; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh
revive
tapy "Player interface"; sleep 3; s 05_player_iface
scrollto 'text="Mini Player"' 12; s 06_mini_setting; near 'text="Mini Player"' 4 6
