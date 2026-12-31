source /tmp/w/cmd/lib.sh
mp; adb shell input tap 1200 540; sleep 1.2; for k in 1 2 3 4 5 6; do adb shell input tap 1557 525; sleep 0.3; done; sleep 3; mp; shot seek1
sleep 8; mp
adb logcat -c
adb shell input tap 1200 540; sleep 1.2; adb shell input tap 120 987; sleep 4; shot next1; texts 30 | cut -c1-100
for i in 1 2 3 4 5 6; do sleep 10; mp; done; shot next2
diag "NuvioPlayerDiag.*(prepare begin|error attempt|firstFrame|READY)|MewSourceFailover|cs-load-links-result" 15
