# v4 add-on priority + failed-lookup fallback on device with fixture add-ons (pass/metafix.py on the runner,
# adb reverse). The same CloudStream title (Home shelf poster 1, else 2/3 until a fixture answers) is opened in
# each scenario; the details source line names the add-on that served it, fixture_meta_prio.txt shows which
# add-ons were asked and when.
#  P1 [A,B]            -> Metadata: Mew Fixture A (B never asked)
#  P2 [B,A]            -> Metadata: Mew Fixture B
#  P3 [A off,B]        -> Metadata: Mew Fixture B (disabled A never asked)
#  F1 [Dead,Slow,A]    -> Metadata: Mew Fixture A after Dead HTTP 500 + Slow 5 s timeout
#  F2 [Dead]           -> Metadata: TMDB (no add-on answered)
source /tmp/w/cmd/pass/mlib2.sh; fixon
scen(){ local nm=$1 order=$2 off=$3 card=$4; setaddons "$order" "$off"; setmeta true; echo "SCEN $nm t=$(date +%s%3N)" >> $FIXLOG
  home0 6; shelfcard $card; sleep 22; anr; detok pr_$nm && detfacts pr_$nm; scrollto 'Metadata: ' 4; local src=$(srcline); echo "PRIO $nm card=$card src=[$src]" | tee -a $L; s pr_$nm; }
CARD=1; for c in 1 2 3; do scen P1 "a b" "" $c; grep -q "PRIO P1 card=$c src=\[text=\"Metadata: Mew Fixture A\"\]" $L && { CARD=$c; break; }; done
echo "PRIO card=$CARD (first shelf poster the fixture add-on answered for)" | tee -a $L
scen P2 "b a" "" $CARD; scen P3 "a b" "a=false" $CARD; scen F1 "dead slow a" "" $CARD; scen F2 "dead" "" $CARD
diag "CloudStreamAddonMeta|Addons/Repository" 12 >> $L
python3 - $L $FIXLOG <<'P' | tee -a $L
import re,sys; L=open(sys.argv[1]).read(); F=open(sys.argv[2]).read()
exp={'P1':'Mew Fixture A','P2':'Mew Fixture B','P3':'Mew Fixture B','F1':'Mew Fixture A','F2':'TMDB'}
for k,v in exp.items():
  m=re.findall(r'PRIO %s card=\d+ src=\[(?:text="Metadata: )?([^"\]]*)"?\]'%k,L); got=m[-1] if m else ''
  seg=F.split('SCEN %s '%k)[-1].split('SCEN ')[0] if ('SCEN %s '%k) in F else ''
  asked=[]
  for a,c in re.findall(r'^FIX \d+ (Mew Fixture \w+) meta/\S+ (\d+)$',seg,re.M):
    if (a,c) not in asked: asked.append((a,c))
  print('PRIOCHECK %s expected=[%s] got=[%s] %s asked_in_order=%s'%(k,v,got,'OK' if got==v else 'MISMATCH',['%s:%s'%x for x in asked][:6]))
P
mclean
