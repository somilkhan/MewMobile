# Retest (v5 of meta_miss): toggle ON with fixture add-on A installed. A title neither A nor TMDB can match keeps
# its CloudStream data: details with Play + "via ... CloudStream" and no "Metadata:" line. Run 53238513791 had no
# add-ons and counted the Profile tab as a fallback (shelfcard tapped the nav); shelfcard now skips the nav.
source /tmp/w/cmd/pass/mlib2.sh; source /tmp/w/cmd/pass/rlib.sh; fixon; setaddons "a" ""; setmeta true; FB=0; MT=0
for n in 1 2 3 4 5 6; do home0 5; shelfcard $n || continue; sleep 20; anr; detok ms3_c$n || continue; detfacts ms3_c$n; waitplay 90
  scrollto 'Metadata: \|Cast\|More like' 4; src=$(srcline); dump; via=$(grep -o 'text="via [^"]*CloudStream"' u.xml | head -1)
  if [ -z "$src" ] && [ -n "$via" ]; then FB=$((FB+1)); echo "FALLBACK ms3_c$n no source line, CloudStream data kept $via" | tee -a $L; s ms3_c${n}_fallback
  elif [ -n "$src" ]; then MT=$((MT+1)); echo "MATCHED ms3_c$n $src" | tee -a $L; else echo "UNCLEAR ms3_c$n (no via line)" | tee -a $L; fi; done
echo "MISSCHECK fallback_titles=$FB matched=$MT of 6 ($([ $FB -gt 0 ] && echo REPRODUCED || echo NOT-REPRODUCED))" | tee -a $L
diag "CloudStreamAddonMeta" 10 >> $L
mclean
