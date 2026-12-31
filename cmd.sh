source /tmp/w/cmd/dlib.sh
setp hero.style=marquee >/dev/null 2>&1; launch 25
for i in 1 2 3; do adb shell input swipe 540 700 540 2000 300; done; sleep 3; s dbg_top
texts 30
