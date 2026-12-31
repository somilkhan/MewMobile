ODIR=qa_20270101/pr104; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh; source /tmp/w/cmd/sz.sh
revive
adb shell input keyevent 4; sleep 3; dump; grep -q 'Start from beginning' u.xml || { adb shell input keyevent 4; sleep 3; }
s 06_details_back; tq "Open in external player"; sleep 12; s 07_ext; lst 40 | grep -v "Leonardo\|Gordon\|Elliot\|Hardy"
