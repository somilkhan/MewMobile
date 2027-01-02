# Retest of the two priority scenarios without UI proof in run 53256835257 (P1, P3, F2 already OK there):
#  P2 [B,A] -> B | F1 [Dead,Slow,A] -> A. P2/F1 stayed on Home (shelfcard scrolled past the row), so each
#  scenario tries the Home shelf card and, if still on Home, opens the same title from Search (Bollyflix row).
source /tmp/w/cmd/pass/mlib2.sh; source /tmp/w/cmd/pass/rlib.sh; fixon
export SHELFDESC='Avengers: Doomsday (2026) Dual Audio {Hi'
scen2(){ local nm=$1 order=$2 off=$3 t; setaddons "$order" "$off"; setmeta true; echo "SCEN $nm t=$(date +%s%3N)" >> $FIXLOG
  for t in 1 2; do home0 6; shelfcard 1 && { sleep 22; anr; dump; grep -q 'text="View Details"' u.xml || break; }; done
  dump; if grep -q 'text="View Details"' u.xml || ! grep -qE 'text="(Play|Resume)"' u.xml; then echo "ROUTE $nm search" >> $L
    tosearch; tq "Search" 0; sleep 1; search "Avengers Doomsday"; sleep 20; anr; scrollto "Bollyflix · CloudStream" 20 || echo "ROW Bollyflix not in 20 drags" >> $L; rowcard "Bollyflix · CloudStream" >> $L; sleep 15; anr
  else echo "ROUTE $nm home" >> $L; fi
  detok pr4_$nm && detfacts pr4_$nm; waitplay 120; scrollto 'Metadata: ' 4; local src=$(srcline); echo "PRIO $nm src=[$src]" | tee -a $L; s pr4_$nm; }
scen2 P2 "b a" ""; scen2 F1 "dead slow a" ""
diag "CloudStreamAddonMeta" 12 >> $L
python3 - $L $FIXLOG <<'P' | tee -a $L
import re,sys; L=open(sys.argv[1]).read(); F=open(sys.argv[2]).read()
for k,v in {'P2':'Mew Fixture B','F1':'Mew Fixture A'}.items():
  m=re.findall(r'PRIO %s src=\[(?:text="Metadata: )?([^"\]]*)"?\]'%k,L); got=m[-1] if m else ''
  seg=F.split('SCEN %s '%k)[-1].split('SCEN ')[0]; asked=[]
  for a,c in re.findall(r'^FIX \d+ (Mew Fixture \w+) meta/\S+ (\d+)$',seg,re.M):
    if (a,c) not in asked: asked.append((a,c))
  print('PRIOCHECK %s expected=[%s] got=[%s] %s asked_in_order=%s'%(k,v,got,'OK' if got==v else 'MISMATCH',['%s:%s'%x for x in asked][:6]))
P
[ $(grep -c 'PRIOCHECK .* OK ' $L) -eq 2 ] || MISS=$((MISS+1))
mclean
