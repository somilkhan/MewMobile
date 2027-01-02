# Retest (v5 of meta_prio): same scenarios, fixture add-ons; after P1 finds a title fixture A answers, every later
# scenario opens that SAME title by content-desc (run 53238513791: P2/P3/F1 NOTFOUND shelfcard, P1 c1/c2 hit Home)
#  P1 [A,B] -> A | P2 [B,A] -> B | P3 [A off,B] -> B | F1 [Dead,Slow,A] -> A | F2 [Dead] -> TMDB
source /tmp/w/cmd/pass/mlib2.sh; source /tmp/w/cmd/pass/rlib.sh; fixon
scen(){ local nm=$1 order=$2 off=$3 card=$4 t; setaddons "$order" "$off"; setmeta true; echo "SCEN $nm t=$(date +%s%3N)" >> $FIXLOG
  for t in 1 2 3; do home0 6; shelfcard $card && { sleep 22; anr; dump; grep -q 'text="View Details"' u.xml || break; }; done
  detok pr3_$nm && detfacts pr3_$nm; waitplay 120; scrollto 'Metadata: ' 4; local src=$(srcline); echo "PRIO $nm card=$card src=[$src]" | tee -a $L; s pr3_$nm; }
CARD=1; for c in 1 2 3 4; do SHELFDESC= scen P1 "a b" "" $c; grep -q "PRIO P1 card=$c src=\[text=\"Metadata: Mew Fixture A\"\]" $L && { CARD=$c; PDESC=$LASTDESC; break; }; done
echo "PRIO card=$CARD desc='$PDESC'" | tee -a $L
export SHELFDESC="$PDESC"; scen P2 "b a" "" $CARD; scen P3 "a b" "a=false" $CARD; scen F1 "dead slow a" "" $CARD; scen F2 "dead" "" $CARD; unset SHELFDESC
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
[ $(grep -c 'PRIOCHECK .* OK ' $L) -eq 5 ] || MISS=$((MISS+1))
mclean
