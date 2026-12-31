source /tmp/w/cmd/qlib.sh
revive
tapx "Search" 0; sleep 3; dump; grep -c EditText u.xml; search "Interstellar"; sleep 18; s 90_search; texts 30
tapx "Interstellar" 0 || tap "Interstellar"; sleep 12; s 91_details; texts 45
