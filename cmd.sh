. /tmp/w/cmd/lib.sh
adb shell input tap 540 1121; sleep 3
ui cur | head -20
ui cur >/dev/null
python3 - <<'P' > /tmp/xy
import re
x=open('cur.xml').read()
for m in re.finditer(r'<node[^>]*>',x):
    n=m.group(0)
    if 'android.widget.EditText' in n:
        b=list(map(int,re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',n).groups())); print((b[0]+b[2])//2,(b[1]+b[3])//2); break
P
cat /tmp/xy; adb shell input tap $(cat /tmp/xy); sleep 1
adb shell input text "https://raw.githubusercontent.com/Faisal0786/Desi/main/repo.json"; sleep 1; adb shell input keyevent 111; sleep 1
ui cur | head -20; shot r157
