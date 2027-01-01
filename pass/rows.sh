# Row styles (top + last row scrolled for pill clearance), cards, Expanding label nav, card->details transition
setp hero.style=classic cards.style=classic nav.style=classic >/dev/null; legacy default
for r in spotlight_first centre_peek two_row_grid expand_on_tap wall; do setp rows.style=$r rows.topTen=off >/dev/null; home0 6; up; sv row_$r "Home source|Home"; toend; s row_${r}_end; done
setp rows.style=classic rows.topTen=first_row >/dev/null; home0 6; up; s row_top10; toend; s row_top10_end
setp rows.topTen=off >/dev/null
for c in caption_overlay meta_line art_only classic; do setp cards.style=$c >/dev/null; home0 6; up; s card_$c
  [ $c = art_only ] && { echo "== Art only card contentDescription (uiautomator):" >> $L; dump; python3 - $H <<'P' >> $L
import re,sys,html
s=open('u.xml').read(); H=int(sys.argv[1])
for n in re.findall(r'<node [^>]*>',s):
  d=html.unescape(re.search(r'content-desc="([^"]*)"',n).group(1)); y=int(re.search(r'bounds="\[\d+,(\d+)\]',n).group(1))
  if d and H*0.2<y<H*0.85: print('  desc:',d[:120])
P
  cp u.xml $O/card_art_only_uidump.xml; }
  [ $c = meta_line ] && { toend; s card_meta_line_end; }; done
setp nav.style=expanding_label >/dev/null; home0 6; s nav_expanding_home
anim0 0; tq "Search" $((H*80/100)); sleep 1.5; s nav_expanding_search_a0; tq "Library" $((H*80/100)); sleep 1.5; s nav_expanding_library_a0; tq "Home" $((H*80/100)); sleep 1.5; s nav_expanding_home_a0; anim0 1
setp nav.style=split_search >/dev/null; home0 6; s nav_split_search
setp nav.style=classic >/dev/null; home0 6; homecard; for k in 1 2 3 4; do adb exec-out screencap -p > $O/card_to_details_t$k.png; done; sleep 6; s card_to_details_done
for k in 1 2 3 4; do f=$O/card_to_details_t$k.png; [ $(stat -c %s $f) -gt 20000 ] || { echo "SHOT-FAILED card_to_details_t$k"; rm -f $f; }; done
