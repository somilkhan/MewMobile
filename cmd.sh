. /tmp/w/cmd/lib.sh
addrepo(){ ui cur >/dev/null; tapt "Repository URL, MegaProvider" cur 1; adb shell input text "$1"; sleep 1; adb shell input keyevent 111; sleep 1; ui cur >/dev/null; tapx "Add repository" cur 1 1; sleep 10; }
addrepo "https://raw.githubusercontent.com/SaurabhKaperwan/CSX/builds/CS.json"
ui j1 | head -60; shot j1
