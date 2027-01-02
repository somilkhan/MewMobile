# v4 Settings row on device: tap the TITLE text and then the DESCRIPTION text (not the Switch), prefs must flip
# each time; row height >= 48dp (mobile-android-design: touch targets); relaunch keeps the value.
# (meta_row 8833c9700: Compose toggle nodes carry no text in uiautomator, so the row was looked up by text and
# never tapped. Now the title/description text nodes are tapped at their own centres, inside the row node.)
source /tmp/w/cmd/pass/mlib2.sh; setmeta false; launch 6; settoggle row2_off
rowinfo(){ dump; python3 - $DN <<'P' | tee -a $L
import re,sys; s=open('u.xml').read(); dn=int(sys.argv[1]); B=lambda n: tuple(map(int,re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',n).groups()))
nodes=re.findall(r'<node [^>]*>',s)
def find(t): return next((B(n) for n in nodes if ('text="%s"'%t) in n),None)
ti=find('Use add-on metadata for CloudStream titles'); de=None
if ti:
  de=next((B(n) for n in nodes if re.search(r' text="[^"]{12,}"',n) and abs(B(n)[0]-ti[0])<=8 and ti[3]-2<=B(n)[1]<=ti[3]+200),None)
row=next((B(n) for n in nodes if 'checkable="true"' in n and ti and B(n)[0]<=ti[0] and B(n)[1]<=ti[1] and B(n)[2]>=ti[2] and B(n)[3]>=ti[3]),None)
h=(row[3]-row[1])*160/dn if row else 0
print('ROWINFO title=%s desc=%s row=%s row_dp=%.0f min48=%s title_in_row=%s'%(ti,de,row,h,h>=48,bool(row)))
for nm,b in (('title',ti),('desc',de)):
  if b: print('TAPAT',nm,(b[0]+b[2])//2,(b[1]+b[3])//2)
P
}
tapat(){ b=$(grep "^TAPAT $1 " $L | tail -1 | cut -d' ' -f3-); [ -n "$b" ] && { echo "ROWTAP $1 at $b" | tee -a $L; adb shell input tap $b; } || { echo "NOTFOUND row $1" | tee -a $L; MISS=$((MISS+1)); }; }
want(){ adb shell cat $MF 2>/dev/null | grep -q "value=\"$2\"" && echo "ROW-$1 -> $2 ok" | tee -a $L || { echo "ROW-$1 -> $2 FAILED" | tee -a $L; MISS=$((MISS+1)); }; }
rowinfo; tapat title; sleep 2; metaprefs; want TITLE-TAP true; s row2_after_title_tap
rowinfo; tapat desc; sleep 2; metaprefs; want DESC-TAP false; s row2_after_desc_tap
rowinfo; tapat title; sleep 2; want TITLE-TAP2 true
adb shell am force-stop $P; launch 6; settoggle row2_on_persisted; metaprefs; want RELAUNCH true
mclean
