# v4 toggle OFF vs ON on the SAME CloudStream titles (first two posters of the first Home shelf, plus a hero
# Series for episodes): OFF = raw extension data, no source line; ON = add-on/TMDB title + "Metadata:" line,
# same provider ("via ... CloudStream"), same episode count, add-on episode titles on matching S/E.
source /tmp/w/cmd/pass/mlib2.sh
pass1(){ local st=$1; setmeta $st; for n in 1 2; do home0 5; shelfcard $n; sleep 16; anr; detok oo_${st}_c$n && detfacts oo_${st}_c$n
    scrollto 'Metadata: \|Cast\|More like' 4; echo "SRC oo_${st}_c$n: $(srcline)" | tee -a $L; s oo_${st}_c${n}_2; done
  heroopen oo_${st}_series Series 5; detok oo_${st}_series && detfacts oo_${st}_series
  scrollto 'Metadata: ' 4; echo "SRC oo_${st}_series: $(srcline)" | tee -a $L
  for k in 1 2 3; do up; done; sleep 2; s oo_${st}_eps; dump
  grep -oE 'text="[0-9]+ of [0-9]+ episodes"|text="(S[0-9]+ ?E[0-9]+|[0-9]+\. )[^"]*"|text="Episode [0-9]+[^"]*"' u.xml | head -12 | sed "s/^/EPS $st /" | tee -a $L; }
pass1 false; pass1 true
python3 - $L <<'P' | tee -a $L
import re,sys; s=open(sys.argv[1]).read()
for k in ('c1','c2','series'):
  off=re.search(r'DET oo_false_%s via=\[([^\]]*)\] src=\[([^\]]*)\]'%k,s); on=re.search(r'DET oo_true_%s via=\[([^\]]*)\] src=\[([^\]]*)\]'%k,s)
  print('OFFON',k,'off_via=%s off_src=%s | on_via=%s on_src=%s'%(off and off.group(1),off and off.group(2) or '-',on and on.group(1),on and on.group(2) or '-'),
        'same_provider=%s'%(bool(off and on) and off.group(1)==on.group(1)))
eo=re.findall(r'EPS false text="(\d+) of (\d+) episodes"',s); en=re.findall(r'EPS true text="(\d+) of (\d+) episodes"',s)
print('OFFON episodes off=%s on=%s same_count=%s'%(eo[:1],en[:1],eo[:1]==en[:1]))
P
mclean
