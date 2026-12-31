ODIR=qa_20270101/pr104; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh; source /tmp/w/cmd/sz.sh
revive
s 14_mini_top_overlap_pr104; dump; near 'Close mini player' 6 2
tq "Close mini player"; sleep 2; dump; grep -q 'text="Retry"' u.xml && tq "Retry"; sleep 35; s 15_streams; lst 50
