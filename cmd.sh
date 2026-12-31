source /tmp/w/cmd/lib.sh
adb shell input tap 1200 540; sleep 1.2; adb shell input tap 498 987; sleep 3; shot cc1; dump; grep -o 'text="[^"]\+"' u.xml | head -40 | cut -c1-100
