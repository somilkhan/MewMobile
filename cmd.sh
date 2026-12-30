. /tmp/w/cmd/lib.sh
adb shell input tap 886 1335; sleep 15
ui cur | sed -n '32,40p'
ui cur >/dev/null; tapx "Close" cur 2
adb logcat -c
ui cur >/dev/null; tapx "Search" cur 3
ui cur >/dev/null
python3 - <<'P' > /tmp/xy
import re
x=open('cur.xml').read()
for m in re.finditer(r'<node[^>]*>',x):
    n=m.group(0)
    if 'android.widget.EditText' in n:
        b=list(map(int,re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',n).groups())); print((b[0]+b[2])//2,(b[1]+b[3])//2); break
P
adb shell input tap $(cat /tmp/xy); sleep 1; adb shell input text "Oppenheimer"; adb shell input keyevent 66; sleep 20
adb shell input keyevent 111; sleep 1
ui cur | grep -E "CloudStream'|Oppenheimer" | head
