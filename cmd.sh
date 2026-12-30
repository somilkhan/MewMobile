. /tmp/w/cmd/lib.sh
ui cur >/dev/null; tapx "Clear" cur 2
tap 540 1733 2
U="https://raw.githubusercontent.com/SaurabhKaperwan/CSX/builds/CS.json"
i=0; while [ $i -lt ${#U} ]; do adb shell input text "${U:$i:8}"; sleep 2; i=$((i+8)); done
sleep 2
ui cur | grep -E "EditText"
adb shell input keyevent 111; sleep 1
ui cur >/dev/null; tapx "Add repository" cur 15
ui cur | grep -vE "^'' View" | head -40; shot e2
