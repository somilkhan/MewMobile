. /tmp/w/cmd/lib.sh
typeslow(){ s="$1"; while [ -n "$s" ]; do adb shell input text "${s:0:12}"; s="${s:12}"; sleep 0.6; done; }
ui cur >/dev/null; tapx "Add repository" cur 3
ui cur >/dev/null; tapt "Repository URL, MegaProvider" cur 1
typeslow "https://raw.githubusercontent.com/SaurabhKaperwan/CSX/builds/CS.json"; sleep 1
ui cur >/dev/null; grep -o 'text="https[^"]*"' cur.xml
tapx "Add repository" cur 15
ui j1 | head -70; shot j1
