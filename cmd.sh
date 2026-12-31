ODIR=job3_1.1.0; source /tmp/w/cmd/qlib.sh
revive
adb logcat -d -v time | grep -aE "MewSourceFailover|prepare begin|Playback error|cs-load-links" | cut -c1-200 | tail -40
mp; dump; grep -o 'text="[^"]*"' u.xml | head -12
