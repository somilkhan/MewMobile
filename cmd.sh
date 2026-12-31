ODIR=qa_20270101/pr104; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh; source /tmp/w/cmd/sz.sh
revive
diag "MewSourceFailover|StreamsRepo|NuvioPlayerDiag.*(prepare begin|READY)" 12 | cut -c1-200
tq "Go back"; sleep 5; s 18_after_goback; lst 50
