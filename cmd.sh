. /tmp/w/cmd/lib.sh
adb shell am force-stop com.mew.mobile.debug; adb shell monkey -p com.mew.mobile.debug -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 10
ui cur >/dev/null; tapx "Tester" cur 8
ui cur | grep -iE "CloudStream extensions" ; ui cur >/dev/null; tapt "CloudStream extensions" cur 4
ui cur >/dev/null; tapx "Repositories" cur 2
ui cur >/dev/null; tapx "Add repository" cur 3
ui cur >/dev/null
python3 - <<'P' > /tmp/xy
import re
x=open('cur.xml').read()
for m in re.finditer(r'<node[^>]*>',x):
    n=m.group(0)
    if 'android.widget.EditText' in n:
        b=list(map(int,re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',n).groups())); print((b[0]+b[2])//2,(b[1]+b[3])//2); break
P
adb shell input tap $(cat /tmp/xy); sleep 1
for c in "https://raw.githubuser" "content.com/phisher98" "/CXXX/builds/CXXX.json"; do adb shell input text "$c"; sleep 1.5; done
adb shell input keyevent 111; sleep 1
ui cur | grep EditText
ui cur >/dev/null; tapx "Add repository" cur 15
ui cur | grep -iE "repo|extensions ·|error|fail|nsfw|hidden" | head -12; shot r168
