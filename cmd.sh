ODIR=job3_1.1.0; source /tmp/w/cmd/qlib.sh
revive
adb logcat -d -v time | grep -a " 23238)" | grep -aiE "fall|sport|failover|retry|engine|switch|prepare begin|replacement" | grep -v "mpv_log" | cut -c1-220 | sed -n '1,400p' | awk 'NR>0' | tail -30
