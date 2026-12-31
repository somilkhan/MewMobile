source /tmp/w/cmd/lib.sh
adb shell input tap 1200 540; sleep 1.5; shot q1; dump; grep -o 'text="[^"]\+"\|content-desc="[^"]\+"' u.xml | head -30 | cut -c1-100
