# Retest: card -> details. Run 53238513791 shot the CloudStream loading page (spinner + Back) on every device:
# the first CloudStream details load is slow and the check only waited for Back. Warm the card once (same process),
# then measure the second open; "done" must show Play/Resume.
source /tmp/w/cmd/pass/rlib.sh
setp nav.style=classic >/dev/null; home0 5; homecard2; waitplay 300; s r3_card_warm; adb shell input keyevent 4; sleep 3; totop; sleep 1
homecard2; for k in 1 2 3; do s r3_card_to_details_t$k; done; waitplay 120; sv r3_card_to_details_done 'content-desc="Back"' 'text="(Play|Resume)'
adb shell input keyevent 4; sleep 3; anim0 0; totop; sleep 1; homecard2; s r3_card_to_details_a0_t1; waitplay 120; sv r3_card_to_details_a0_done 'content-desc="Back"' 'text="(Play|Resume)'; anim0 1
