source /tmp/w/cmd/lib.sh
adb logcat -c; tapx "MovieBox [Original]"; t0=$(date +%s)
for i in 1 2 3 4 5 6; do sleep 9; mp; done; shot e3a
adb shell input tap 1200 540; sleep 1.2; shot e3ctl
diag "NuvioPlayerDiag.*(prepare begin|error attempt|firstFrame|READY)|MewSourceFailover" 10
