source /tmp/w/cmd/qlib.sh
revive
adb shell cat $F | sed 's/mew_studio_payload_1">[^<]*/mew_studio_payload_1">.../' | head -60
adb shell cat $CF | head -c 1500; echo
setp nav.style=classic >/dev/null 2>&1; launch 4; waitfor "Home source" 45 >/dev/null; sleep 25; s 83_STUDIO_home_wait25; texts 25
sleep 20; s 83_STUDIO_home_wait45
adb shell am force-stop $P; inst 52883417501; launch 4; waitfor "Home source" 45 >/dev/null; sleep 25; s 84_ENH_home_sameData; texts 25
adb shell cat $F | sed 's/mew_studio_payload_1">[^<]*/mew_studio_payload_1">.../' | head -60
