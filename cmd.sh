ODIR=qa_20270101/pr104; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh; source /tmp/w/cmd/sz.sh
revive
adb logcat -d -v time | grep -aiE "cs-load-links|CloudStream|Streams" | grep -v "	at" | cut -c1-260 | tail -25
