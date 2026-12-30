. /tmp/w/cmd/lib.sh
tap 540 1733 2
for c in "https://raw.githubusercontent.com/" "SaurabhKaperwan/CSX/" "builds/CS.json"; do adb shell input text "$c"; sleep 1.5; done
ui cur | grep -E "EditText" ; 
adb shell input keyevent 111; sleep 1
ui cur >/dev/null; tapx "Add repository" cur 12
ui cur | grep -vE "^'' View" | head -40; shot e1
