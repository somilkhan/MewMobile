ODIR=qa_20270101/pr104; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh; source /tmp/w/cmd/sz.sh
revive
adb shell input keyevent 4; sleep 2; adb shell input keyevent 4; sleep 2
adb shell run-as com.mew.mobile.debug sh -c 'grep -il "team" shared_prefs/*' ; adb shell run-as com.mew.mobile.debug sh -c 'grep -io "[a-zA-Z]*[Tt]eam[a-zA-Z]*[^,]\{0,40\}" shared_prefs/* | sort -u | head -20'
launch; sleep 10; s 38_home_top
for i in 1 2 3 4 5 6; do dump; grep -o 'text="[^"]*[Tt]eam[^"]*"' u.xml; adb shell input swipe 540 1800 540 700 600; sleep 2; done; s 39_home_scroll
