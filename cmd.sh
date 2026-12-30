. /tmp/w/cmd/lib.sh
adb shell input keyevent 4; sleep 1; adb shell input keyevent 4; sleep 1;adb shell input keyevent 4; sleep 1
ui cur >/dev/null; tapx "Search" cur 3
ui cur >/dev/null
python3 - <<'P' > /tmp/xy
import re
x=open('cur.xml').read()
m=re.search(r'class="android.widget.EditText"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',x)
a=list(map(int,m.groups())); print((a[0]+a[2])//2,(a[1]+a[3])//2)
P
adb shell input tap $(cat /tmp/xy); sleep 1; adb shell input text "Oppenheimer"; adb shell input keyevent 66; sleep 8
adb shell input keyevent 111; sleep 1
ui cur | head -30; shot r126
