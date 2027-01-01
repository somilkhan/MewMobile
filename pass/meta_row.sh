# v1 (8833c9700) Settings row: tap TITLE then DESCRIPTION text (not the Switch) -> prefs flip; hero a11y text during swap
source /tmp/w/cmd/pass/mlib.sh; setmeta false; launch 6
settoggle row_off
dump; python3 - <<'P' | tee -a $L
import re; s=open('u.xml').read()
for m in re.finditer(r'<node [^>]*>', s):
    n=m.group(0)
    if 'checkable="true"' in n: print('ROWNODE', ' '.join(re.findall(r'(text|content-desc|class|checkable|checked|clickable|bounds)="([^"]*)"', n).__str__()[:300].split()))
P
# tap inside the row away from the Switch: title line (upper-left) then description line (lower-left)
rowtap(){ dump; b=$(python3 - $1 <<'P'
import re,sys; s=open('u.xml').read()
for n in re.findall(r'<node [^>]*>', s):
    if 'checkable="true"' in n and 'Use add-on metadata' in n:
        x1,y1,x2,y2=map(int,re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',n).groups())
        y=y1+(y2-y1)//4 if sys.argv[1]=='title' else y2-(y2-y1)//4
        print(x1+(x2-x1)//4, y); break
P
); [ -n "$b" ] && { echo "ROWTAP $1 at $b" | tee -a $L; adb shell input tap $b; } || { echo "NOTFOUND row $1" | tee -a $L; MISS=$((MISS+1)); }; }
rowtap title; sleep 2; metaprefs; s row_after_title_tap
adb shell cat $MF 2>/dev/null | grep -q 'value="true"' && echo "ROW-TITLE-TAP ON ok" | tee -a $L || echo "ROW-TITLE-TAP FAILED" | tee -a $L
rowtap desc; sleep 2; metaprefs; s row_after_desc_tap
adb shell cat $MF 2>/dev/null | grep -q 'value="false"' && echo "ROW-DESC-TAP OFF ok" | tee -a $L || echo "ROW-DESC-TAP FAILED" | tee -a $L
# hero a11y: content-desc/text of hero nodes at first paint and after swap; count nodes repeating the title
setmeta true; adb shell am force-stop $P; launch 6
a11y(){ dump; python3 - $1 $H <<'P' | tee -a $L
import re,sys; s=open('u.xml').read(); H=int(sys.argv[2]); out=[]
for m in re.finditer(r'<node [^>]*>', s):
    n=m.group(0); b=re.search(r'bounds="\[\d+,(\d+)\]\[\d+,(\d+)\]"',n)
    if not b or int(b.group(1))>H*0.62: continue
    for k in ('text','content-desc'):
        v=re.search(k+r'="([^"]+)"',n)
        if v: out.append(f'{k}={v.group(1)[:90]}')
from collections import Counter
c=Counter(out); print('A11Y',sys.argv[1],' | '.join(out)[:900]); print('A11Y-DUP',sys.argv[1],[k for k,v in c.items() if v>1])
P
}
home0 3; a11y t0; s hero_a11y_t0; sleep 35; a11y t35; s hero_a11y_t35; sleep 10; a11y t45
setmeta false; rm -f /tmp/inst_*
