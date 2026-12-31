source /tmp/w/cmd/dlib.sh
R=somilkhan/MewMobile
O=/tmp/w/out/${ODIR:-studio_v2_e2e}; mkdir -p $O
s(){ adb exec-out screencap -p > $O/$1.png; echo "shot $1"; }
inst(){ id=$(gh api repos/$R/actions/runs/$1/artifacts -q '.artifacts[]|select(.name=="mew-cloudstream-full-debug").id'); echo art=$id; gh api repos/$R/actions/artifacts/$id/zip > /tmp/a.zip; rm -rf /tmp/apk; unzip -o -q /tmp/a.zip -d /tmp/apk; ls -la /tmp/apk; adb install -r -g $(ls /tmp/apk/*.apk | head -1) 2>&1 | tail -2; adb shell pm list packages | grep mew; }
restore(){ adb shell am force-stop $P; adb push /tmp/w/out/backup/mewdata.tgz /data/local/tmp/d.tgz >/dev/null; U=$(adb shell pm list packages -U $P | grep -o 'uid:[0-9]*' | cut -d: -f2); adb shell "cd /data/data/$P && tar xzf /data/local/tmp/d.tgz"; adb shell "chown -R $U:$U /data/data/$P && restorecon -R /data/data/$P"; echo restored uid=$U; }
dumpprefs(){ adb shell cat $F | grep -o 'mew_studio_payload_1">[^<]*' | python3 -c "import sys,html;print(html.unescape(sys.stdin.read())[:1500])"; }
