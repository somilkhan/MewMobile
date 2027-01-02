# cs3-addon-metadata pass helpers v2 (metadata engineer, release/1.3.0 shared session). Source after plib.sh.
# Same APK as the design chunks: never drop the APK marker; every chunk restores toggle OFF, no fixture
# add-ons and hero auto-scroll ON at the end (mclean), so later design chunks see the stock profile.
source /tmp/w/cmd/pass/mlib.sh
AF=/data/data/$P/shared_prefs/nuvio_addons.xml
pushpref(){ adb push $1 /data/local/tmp/pp.xml >/dev/null; U=$(adb shell pm list packages -U $P | grep -o 'uid:[0-9]*' | cut -d: -f2)
  adb shell "cp /data/local/tmp/pp.xml $2 && chown $U:$U $2 && chmod 660 $2 && restorecon $2"; }
# setaddons "a b" "a=false": install fixture add-ons in this order for profile 1 (cold process); "" removes them
setaddons(){ adb shell am force-stop $P; if [ -z "$1" ]; then adb shell rm -f $AF; echo "ADDONS none" | tee -a $L; return; fi
  python3 - "$1" "$2" > /tmp/ad.xml <<'P'
import sys,html
order=sys.argv[1].split(); off=dict(kv.split('=') for kv in sys.argv[2].split()) if sys.argv[2] else {}
urls=['http://127.0.0.1:8765/%s/manifest.json'%k for k in order]
en=['%s\t%s'%(u,'false' if off.get(k)=='false' else 'true') for k,u in zip(order,urls)]
e=lambda s: html.escape(s,quote=False)
print('<?xml version="1.0" encoding="utf-8" standalone="yes" ?>\n<map>\n    <string name="installed_manifest_urls_1">%s</string>\n    <string name="installed_manifest_enabled_states_1">%s</string>\n</map>'%(e('\n'.join(urls)),e('\n'.join(en))))
P
  pushpref /tmp/ad.xml $AF; echo "ADDONS order='$1' off='$2'" | tee -a $L; }
# setcat key=value on the Home catalog settings payload (hero auto-scroll)
setcat(){ adb shell am force-stop $P; adb shell cat $CF > /tmp/cs.xml; KEY=catalog_settings_payload_1 python3 /tmp/w/cmd/setp.py /tmp/cs.xml "$@" >/dev/null; pushpref /tmp/cs.xml $CF; echo "CAT $*" | tee -a $L; }
fixon(){ FIXLOG=$O/fixture_$CH.txt; : > $FIXLOG; python3 /tmp/w/cmd/pass/metafix.py 8765 $FIXLOG & FIXPID=$!; sleep 1; adb reverse tcp:8765 tcp:8765 >/dev/null
  curl -s -m 5 http://127.0.0.1:8765/a/manifest.json | head -c 100 | sed 's/^/FIXTURE-UP /' | tee -a $L; echo | tee -a $L; }  # device reach = requests in $FIXLOG
fixoff(){ adb reverse --remove tcp:8765 >/dev/null 2>&1; kill $FIXPID 2>/dev/null; }
mclean(){ fixoff; setaddons ""; setcat heroAutoScrollEnabled=true; setmeta false; }
# Home CloudStream shelf: tap the Nth (1-based) poster of the first "Home" shelf; logs its content-desc
shelfcard(){ local y k; for k in 1 2 3; do y=$(homecard_y); [ "$y" -gt 0 ] && [ "$y" -lt $((H*55/100)) ] && break
  [ "$y" -gt 0 ] && vdrag $y $((H*35/100)) 600 || vdrag $((H*70/100)) $((H*40/100)) 500; sleep 2; done
  dump; b=$(python3 - $1 $y $W <<'P'
import re,sys
n=int(sys.argv[1]); hy=int(sys.argv[2]); W=int(sys.argv[3]); s=open('u.xml').read(); seen=[]
for m in re.finditer(r'<node [^>]*>',s):
  t=m.group(0); d=re.search(r'content-desc="([^"]*)"',t).group(1); c=re.search(r'clickable="(\w+)"',t).group(1)
  x1,y1,x2,y2=map(int,re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',t).groups())
  if d and hy<y1<hy+W*0.9 and x2-x1>W/8 and all(abs(x1-a)>20 for a,_,_,_ in seen): seen.append((x1,(x1+x2)//2,(y1+y2)//2,d))
seen.sort()
if len(seen)>=n: _,x,y,d=seen[n-1]; print(x,y,d[:70].replace(' ','_'))
P
); set -- $b; [ -n "$2" ] && { echo "SHELFCARD at $1 $2 '$3'" | tee -a $L; adb shell input tap $1 $2; } || { echo "NOTFOUND shelfcard" | tee -a $L; MISS=$((MISS+1)); }; }
# details facts for the log: via line, source line, first texts, Play button
detfacts(){ dump; echo "DET $1 via=[$(grep -o 'text="via [^"]*"' u.xml | head -1)] src=[$(grep -o 'text="Metadata: [^"]*"' u.xml | head -1)] play=[$(grep -oE 'text="(Play|Resume)[^"]*"' u.xml | head -1)]" | tee -a $L; herotxt $1; }
# meta chunks always run on the Default hero (the design chunks may have left a Studio style selected)
legacy default
