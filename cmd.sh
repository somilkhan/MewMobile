source /tmp/w/cmd/lib.sh
adb shell input tap 1200 400; sleep 1; shot ctl; texts 40
dump; grep -o 'content-desc="[^"]*"' u.xml | sort -u | head -30
