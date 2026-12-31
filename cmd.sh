source /tmp/w/cmd/qlib.sh
studio; s 10_hub; texts 80
for i in 1 2 3; do adb shell input swipe 540 1800 540 900 400; sleep 1.5; done; s 11_hub_scrolled; texts 80
for i in 1 2 3; do adb shell input swipe 540 1800 540 900 400; sleep 1.5; done; s 12_hub_bottom; texts 80
