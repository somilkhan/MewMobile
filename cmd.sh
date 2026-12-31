ODIR=job3_1.1.0; source /tmp/w/cmd/qlib.sh
revive
mp; sleep 20; mp; s 13_play_b; diag "MewSourceFailover|NuvioPlayerDiag.*(prepare begin|READY|terminal|state=)" 8
