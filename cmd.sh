source /tmp/w/cmd/lib.sh
dump; grep -q "isn't responding" u.xml && tap "Wait"
adb shell input tap 1200 250; sleep 1; pos; shot p1
sleep 10; adb shell input tap 1200 250; sleep 1; pos
tapx "Seek forward 10 seconds"; sleep 0.5; tapx "Seek forward 10 seconds"; sleep 0.5; tapx "Seek forward 10 seconds"; sleep 2; pos; shot p2
diag "NuvioPlayerDiag" 6
adb shell dumpsys media_session | grep -m2 "state=PlaybackState"
