ODIR=qa_20270101/pr104; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh; source /tmp/w/cmd/sz.sh
revive
tq "Maximum"; sleep 2; s 26_q_max
dunestreams; pb maximum; s 27_streams_max
for k in 1 2 3 4; do adb shell input keyevent 4; sleep 1.5; done
toprof; findup 'text="Playback"' 6; tq "Playback" 300; sleep 3; tq "Stream selection" 300; sleep 3; tq "Preferences" 300; sleep 3; findup 'Quality profile' 5; tq "Efficiency"; sleep 2
dunestreams; pb efficiency; s 28_streams_eff
