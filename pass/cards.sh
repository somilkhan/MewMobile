# Cards (cycle 3): Backdrop title, Meta line (second line must read "YEAR · IMDb X.X" or the type on >=3 cards),
# Art only contentDescription, stored caption_overlay -> renders Art only; Split search labels; card->details frames
setp hero.style=classic rows.style=classic rows.topTen=off nav.style=classic >/dev/null; legacy default
metaline(){ dump; python3 - $H "$1" <<'P' >> $L
import re,sys,html
s=open('u.xml').read(); H=int(sys.argv[1]); ok=[]; other=[]
for n in re.findall(r'<node [^>]*>',s):
  t=html.unescape(re.search(r' text="([^"]*)"',n).group(1)); y=int(re.search(r'bounds="\[\d+,(\d+)\]',n).group(1))
  if not t or not (H*0.15<y<H*0.88): continue
  if re.fullmatch(r'((19|20)\d\d( · IMDb \d+(\.\d)?)?|IMDb \d+(\.\d)?|Movie|Series)',t): ok.append(t)
print('METALINE',sys.argv[2],'lines=%d'%len(ok),' | '.join(ok[:12]))
print('METALINE-CHECK',sys.argv[2],'PASS' if len(ok)>=3 else 'FAIL','(>=3 cards with year/IMDb or type)')
P
}
for c in backdrop_title meta_line art_only caption_overlay classic; do setp cards.style=$c >/dev/null; home0 5; up; y=$(homecard_y); [ "$y" -gt 0 ] && vdrag $y $((H*22/100)) 600; sleep 3; sv card_$c "Home source"
  [ $c = meta_line ] && { sleep 20; metaline card_meta_line_20s; s card_meta_line_20s; toend; sv card_meta_line_end "Home source"; metaline card_meta_line_end; }
  [ $c = art_only ] && { echo "== Art only card contentDescription (uiautomator):" >> $L; dump; python3 - $H <<'P' >> $L
import re,sys,html
s=open('u.xml').read(); H=int(sys.argv[1])
for n in re.findall(r'<node [^>]*>',s):
  d=html.unescape(re.search(r'content-desc="([^"]*)"',n).group(1)); y=int(re.search(r'bounds="\[\d+,(\d+)\]',n).group(1))
  if d and H*0.2<y<H*0.85: print('  desc:',d[:120])
P
  cp u.xml $O/card_art_only_uidump.xml; }
  [ $c = caption_overlay ] && getp card_caption_overlay_stored; done
setp cards.style=classic >/dev/null
setp nav.style=expanding_label >/dev/null; home0 5; sv nav_expanding_home "Home source"
anim0 0; tq "Search" $((H*80/100)); sleep 1.5; s nav_expanding_search_a0; tq "Library" $((H*80/100)); sleep 1.5; s nav_expanding_library_a0; tq "Home" $((H*80/100)); sleep 1.5; s nav_expanding_home_a0; anim0 1
# Split search: labels 11sp/16sp, "Sports", "Profile" under the avatar; log the label text nodes + bounds
setp nav.style=split_search >/dev/null; home0 5; sv nav_split_search "Home source"; dump; python3 - $H <<'P' >> $L
import re,sys,html
s=open('u.xml').read(); H=int(sys.argv[1])
for n in re.findall(r'<node [^>]*>',s):
  t=html.unescape(re.search(r' text="([^"]*)"',n).group(1)); d=html.unescape(re.search(r'content-desc="([^"]*)"',n).group(1))
  b=re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',n); y=int(b.group(2))
  if y>H*0.85 and (t or d): print('NAVITEM text=%r desc=%r bounds=[%s,%s][%s,%s]'%(t,d,*b.groups()))
P
cp u.xml $O/nav_split_search_uidump.xml
# card -> details (cycle 3): tap only after the drag has settled, frames t1-t3 straight after the tap, then done on details
setp nav.style=classic >/dev/null; home0 5; homecard2; for k in 1 2 3; do s card_to_details_t$k; done
waitfor 'content-desc="Back"' 30 >/dev/null; sleep 4; sv card_to_details_done 'content-desc="Back"'
# same at animator 0 (reduced motion: no shared transition, details appear directly)
adb shell input keyevent 4; sleep 2; anim0 0; home0 5; homecard2; s card_to_details_a0_t1; waitfor 'content-desc="Back"' 30 >/dev/null; sleep 3; sv card_to_details_a0_done 'content-desc="Back"'; anim0 1
