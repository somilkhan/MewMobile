source /tmp/w/cmd/lib.sh
P=com.mew.mobile.debug
adb shell am force-stop $P; adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 22
tapx "Profile"; sleep 2; for i in 1 2 3 4; do adb shell input swipe 540 1900 540 800 400; sleep 1; done; tapx "Mew Enhanced"; sleep 3
for k in 1 2 3 4 5 6; do texts 40 | cut -c1-80; echo ----; adb shell input swipe 540 1800 540 700 500; sleep 2; done
