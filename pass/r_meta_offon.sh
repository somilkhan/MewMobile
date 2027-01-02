# Retest (v5 of meta_offon2): toggle OFF vs ON on the SAME two CloudStream titles with fixture add-on A installed.
# Run 53238513791 had no add-ons (ADDONS none) and compared different posters each pass.
# OFF = extension data, no "Metadata:" line; ON = "Metadata: Mew Fixture A" (or TMDB when A has no entry), same provider.
source /tmp/w/cmd/pass/mlib2.sh; source /tmp/w/cmd/pass/rlib.sh; fixon; setaddons "a" ""
declare -A D
open1(){ local n=$1 t; for t in 1 2 3; do home0 6; shelfcard $n && { sleep 18; anr; dump; grep -q 'text="View Details"' u.xml || return 0; }; done; return 1; }
for st in false true; do setmeta $st; for n in 1 2; do
  if [ $st = false ]; then SHELFDESC=; open1 $n; D[$n]=$LASTDESC; else SHELFDESC="${D[$n]}" open1 $n; fi
  detok oo3_${st}_c$n && detfacts oo3_${st}_c$n; waitplay 120; scrollto 'Metadata: \|Cast\|More like' 4; echo "SRC oo3_${st}_c$n: $(srcline)" | tee -a $L; s oo3_${st}_c${n}_2; done; done
python3 - $L <<'P' | tee -a $L
import re,sys; s=open(sys.argv[1]).read()
for k in ('c1','c2'):
  g=lambda st: re.findall(r'DET oo3_%s_%s via=\[([^\]]*)\] src=\[([^\]]*)\]'%(st,k),s)
  o=g('false'); n=g('true'); src_on=re.findall(r'SRC oo3_true_%s: (.*)'%k,s); src_off=re.findall(r'SRC oo3_false_%s: (.*)'%k,s)
  o=o[-1] if o else None; n=n[-1] if n else None
  ok = bool(o and n) and o[0]==n[0] and o[0]!='' and (src_off[-1].strip() if src_off else '')=='' and 'Metadata:' in (src_on[-1] if src_on else '')
  print('OFFON3',k,'off=%s on=%s src_off=[%s] src_on=[%s]'%(o,n,src_off[-1:] ,src_on[-1:]),'OK' if ok else 'MISMATCH')
P
grep -q 'OFFON3 c1 .* OK' $L || MISS=$((MISS+1)); grep -q 'OFFON3 c2 .* OK' $L || MISS=$((MISS+1))
mclean
