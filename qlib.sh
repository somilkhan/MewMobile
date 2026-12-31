source /tmp/w/cmd/dlib.sh
R=somilkhan/MewMobile
O=/tmp/w/out/${ODIR:-studio_v2_e2e}; mkdir -p $O
s(){ adb exec-out screencap -p > $O/$1.png; echo "shot $1"; }
inst(){ id=$(gh api repos/$R/actions/runs/$1/artifacts -q '.artifacts[]|select(.name=="mew-cloudstream-full-debug").id'); echo art=$id; gh api repos/$R/actions/artifacts/$id/zip > /tmp/a.zip; rm -rf /tmp/apk; unzip -o -q /tmp/a.zip -d /tmp/apk; ls -la /tmp/apk; adb install -r -d -g $(ls /tmp/apk/*.apk | head -1) 2>&1 | tail -2; adb shell pm list packages | grep mew; }
restore(){ adb shell am force-stop $P; adb push /tmp/w/out/backup/mewdata.tgz /data/local/tmp/d.tgz >/dev/null; U=$(adb shell pm list packages -U $P | grep -o 'uid:[0-9]*' | cut -d: -f2); adb shell "cd /data/data/$P && tar xzf /data/local/tmp/d.tgz"; adb shell "chown -R $U:$U /data/data/$P && restorecon -R /data/data/$P"; echo restored uid=$U; }
dumpprefs(){ adb shell cat $F | grep -o 'mew_studio_payload_1">[^<]*' | python3 -c "import sys,html;print(html.unescape(sys.stdin.read())[:1500])"; }
studio(){ prof; for i in 1 2 3 4; do adb shell input swipe 540 1900 540 800 300; sleep 0.7; done; tapx "Mew Studio" >/dev/null || tap "Mew Studio"; sleep 3; }
spage(){ studio; for i in 1 2 3 4 5 6; do dump; grep -q "text=\"$1\"" u.xml && break; adb shell input swipe 540 1800 540 1000 400; sleep 1.5; done; tapx "$1" >/dev/null || tap "$1"; sleep 3; }
burst(){ for k in $(seq 1 ${2:-5}); do adb shell input tap $NX; adb exec-out screencap -p > $O/$1_b$k.png; done; }
nextxy(){ dump; NX=$(python3 -c "
import re;s=open('u.xml').read()
for n in re.findall(r'<node [^>]*>',s):
  if 'content-desc=\"Next style\"' in n:
    a=list(map(int,re.findall(r'\d+',re.search(r'bounds=\"([^\"]*)\"',n).group(1))));print((a[0]+a[2])//2,(a[1]+a[3])//2);break"); echo NX=$NX; }
hub(){ for k in 1 2 3 4; do dump; grep -q 'text="Mew Studio"' u.xml && break; adb shell input keyevent 4; sleep 1.5; done; dump; grep -q 'text="Mew Studio"' u.xml || studio; }
spage(){ hub; for i in 1 2 3 4; do adb shell input swipe 540 900 540 1900 200; sleep 0.4; done; sleep 1; for i in 1 2 3 4 5 6; do dump; grep -q "text=\"$1\"" u.xml && break; adb shell input swipe 540 1800 540 1100 400; sleep 1.5; done; tapx "$1" >/dev/null || tap "$1"; sleep 3; dump; grep -q 'text="Mew Studio"' u.xml && echo "PAGE-NOT-OPEN $1" || echo "PAGE-OPEN $1"; }
# tap first radio/tile option whose text == $1
opt(){ tapx "$1" ${2:-0}; }
fg(){ adb shell dumpsys window | grep -q "mCurrentFocus.*$P" || { adb shell cmd statusbar collapse; launch 4; waitfor "Home source" 45 >/dev/null; sleep 5; echo FG-relaunch; }; }
hub(){ fg; for k in 1 2 3; do dump; grep -q 'text="Mew Studio"' u.xml && break; adb shell input keyevent 4; sleep 1.5; fg; done; dump; grep -q 'text="Mew Studio"' u.xml || studio; }
totop(){ for i in 1 2 3 4; do adb shell input swipe 540 1200 540 2000 200; sleep 0.4; done; sleep 1; }
prof(){ fg; for k in 1 2 3 4; do dump; grep -q 'content-desc="Profile"\|content-desc="Tester"\|content-desc="Open navigation' u.xml && break; adb shell input keyevent 4; sleep 1.5; fg; done; dump; if grep -q 'content-desc="Profile"' u.xml; then tapx "Profile" >/dev/null; elif grep -q 'content-desc="Tester"' u.xml; then tapx "Tester" >/dev/null; else tap "Open navigation" >/dev/null; sleep 1.5; tapx "Profile" >/dev/null || tapx "Tester"; fi; sleep 2; }
pp(){ adb shell cat $F | grep -o 'mew_studio_payload_1">[^<]*' | python3 -c "
import sys,html,json
s=html.unescape(sys.stdin.read().split('\">',1)[1]); d=json.loads(s); print({k:v for k,v in d.items() if k not in ('presets','ui')})"; }
