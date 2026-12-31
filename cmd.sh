ODIR=qa_20270101/pr104; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh; source /tmp/w/cmd/sz.sh
revive
sleep 20; mp; diag "MewSourceFailover|NuvioPlayerDiag.*(prepare begin|READY|error attempt)" 10 | cut -c1-220
adb shell input keyevent 127; sleep 1; showctl; s 08_player; lst 30
