ODIR=job3_1.1.0; source /tmp/w/cmd/qlib.sh
revive
adb shell pidof $P; adb logcat -d -v time | grep -aiE "falling back|fallback|sport|failover|prepare begin" | grep -v "mpv_log" | cut -c1-220 | tail -24
