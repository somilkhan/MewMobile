ODIR=qa_20270101/pr104; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh; source /tmp/w/cmd/sz.sh
revive
tq "H.264"; sleep 1; tq "< 5 GB"; sleep 1; dump; tq "Show" 2100 || true; b=$(grep -o 'text="Show [0-9]* streams"' u.xml); echo $b; tapx "$(echo $b | sed 's/text="//;s/"$//')"; sleep 3; pb filtered_h264_lt5; s 23_filtered
tq "Filters"; sleep 2; tq "Reset"; sleep 1; dump; b=$(grep -o 'Show [0-9]* streams' u.xml | head -1); tapx "$b"; sleep 3; pb reset
tq "Best match" 700; sleep 3; s 24_sort_sheet; lst 40
