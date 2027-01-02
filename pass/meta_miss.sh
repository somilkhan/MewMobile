# v4 missing-id / no-confident-match fallback (where reproducible): toggle ON, no meta add-ons (TMDB only).
# Opens Home shelf posters 1-6; any details without a "Metadata:" line but with Play + "via ... CloudStream" is
# the CloudStream-data fallback (FALLBACK line + shot). NOT REPRODUCED if every title matched.
source /tmp/w/cmd/pass/mlib2.sh; setaddons ""; setmeta true; FB=0
for n in 1 2 3 4 5 6; do home0 4; shelfcard $n; sleep 20; anr; detok ms_c$n || continue; detfacts ms_c$n
  scrollto 'Metadata: \|Cast\|More like' 4; src=$(srcline)
  if [ -z "$src" ]; then FB=$((FB+1)); echo "FALLBACK ms_c$n no source line, CloudStream data kept" | tee -a $L; s ms_c${n}_fallback; else echo "MATCHED ms_c$n $src" | tee -a $L; fi; done
echo "MISSCHECK fallback_titles=$FB of 6 ($([ $FB -gt 0 ] && echo REPRODUCED || echo NOT-REPRODUCED))" | tee -a $L
diag "CloudStreamAddonMeta" 10 >> $L
mclean
