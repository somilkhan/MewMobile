# Cards (Art only contentDescription via uiautomator), Expanding label nav + tab switch at animator 0, card->details transition
setp hero.style=classic rows.style=classic rows.topTen=off nav.style=classic >/dev/null; legacy default
for c in caption_overlay meta_line art_only classic; do setp cards.style=$c >/dev/null; home0 5; up; y=$(homecard_y); [ "$y" -gt 0 ] && vdrag $y $((H*22/100)) 600; sleep 2; sv card_$c "Home source"
  [ $c = art_only ] && { echo "== Art only card contentDescription (uiautomator):" >> $L; dump; python3 - $H <<'P' >> $L
import re,sys,html
s=open('u.xml').read(); H=int(sys.argv[1])
for n in re.findall(r'<node [^>]*>',s):
  d=html.unescape(re.search(r'content-desc="([^"]*)"',n).group(1)); y=int(re.search(r'bounds="\[\d+,(\d+)\]',n).group(1))
  if d and H*0.2<y<H*0.85: print('  desc:',d[:120])
P
  cp u.xml $O/card_art_only_uidump.xml; }
  [ $c = meta_line ] && { toend; sv card_meta_line_end "Home source"; }; done
setp nav.style=expanding_label >/dev/null; home0 5; sv nav_expanding_home "Home source"
anim0 0; tq "Search" $((H*80/100)); sleep 1.5; s nav_expanding_search_a0; tq "Library" $((H*80/100)); sleep 1.5; s nav_expanding_library_a0; tq "Home" $((H*80/100)); sleep 1.5; s nav_expanding_home_a0; anim0 1
setp nav.style=split_search >/dev/null; home0 5; sv nav_split_search "Home source"
setp nav.style=classic >/dev/null; home0 5; homecard; for k in 1 2 3 4; do adb exec-out screencap -p > $O/card_to_details_t$k.png; done; sleep 6; s card_to_details_done
for k in 1 2 3 4; do f=$O/card_to_details_t$k.png; [ $(stat -c %s $f) -gt 15000 ] || { echo "SHOT-FAILED card_to_details_t$k"; rm -f $f; }; done
