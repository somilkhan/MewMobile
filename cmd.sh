. /tmp/w/cmd/lib.sh
for i in 1 2 3 4 5 6; do adb shell input swipe 540 800 540 2000 300; done; sleep 1
for i in 1 2; do adb shell input swipe 540 1900 540 900 400; sleep 1; done
ui cur > /tmp/u.txt; grep -n "EditText\|Search plugin" /tmp/u.txt | head -3
