# Retest 2 (small): r_cards' second open fell back to another (cold) card ("homecard2 no card node"), so t2/t3 were
# the loading page again. Reopen the warmed card by tapping the same coordinates (Back keeps Home's scroll position).
source /tmp/w/cmd/pass/rlib.sh
setp nav.style=classic >/dev/null; home0 5; r=$(homecard2); echo "$r"; echo "$r" >> $L; set -- $(echo "$r" | grep -o 'tap [0-9]* [0-9]*' | tail -1); X=$2; Y=$3
waitplay 300; s r3b_card_warm; adb shell input keyevent 4; sleep 4; dump; grep -qE "$HOMEMARK" u.xml || { adb shell input keyevent 4; sleep 3; }
echo "REOPEN tap $X $Y" >> $L; adb shell input tap $X $Y; for k in 1 2 3; do s r3b_card_to_details_t$k; done; waitplay 120; sv r3b_card_to_details_done 'content-desc="Back"' 'text="(Play|Resume)'
