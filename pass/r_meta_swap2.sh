# r_meta_swap2: run 53256835257 sampled a Home restored mid-page (no "View Details", Continue Watching at y=25);
# this version scrolls Home to the top right after launch and keeps start/end shots.
# r3 (v5, /root): clears the hero disk cache first (run 53238513791 raw=0 NO-SWAP counted as PASS); NO-SWAP is now not_found.
# v4 Home hero swap on ONE item without a layout jump (interaction-design: keep layout stable while content
# loads). Toggle ON, hero cache cleared, hero auto-scroll OFF so the page stays put. Samples the hero every
# ~2 s for 60 s from cold start: title (content-desc), "View Details" top, "Continue Watching" header top.
# Shots swap_<pass>_before / _after are the samples on either side of the first title change. Runs with
# animations on and with animations off (reduced motion). Verdict line: SWAPCHECK pass= verdict=PASS|JUMP|NO-SWAP.
source /tmp/w/cmd/pass/mlib2.sh; source /tmp/w/cmd/pass/rlib.sh; fixon
RAW='(480p|720p|1080p|2160p|WEB-?DL|WEB-?Rip|HDTC|HDRip|BluRay|DS4K|UNCUT|\[|\(Season|Season [0-9]+\)|\([12][0-9]{3}\))'
sample(){ dump; python3 - $H "$RAW" <<'P'
import re,sys,html; s=open('u.xml').read(); H=int(sys.argv[1]); raw=re.compile(sys.argv[2])
B=lambda n: tuple(map(int,re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',n).groups()))
skip={'Back','IMDb','Profile','Home','Search','Library','Settings','Open menu','Mew'}
title=None; vd=cw=-1
for n in re.findall(r'<node [^>]*>',s):
  d=html.unescape(re.search(r'content-desc="([^"]*)"',n).group(1)); t=re.search(r' text="([^"]*)"',n).group(1); b=B(n)
  if title is None and d and d not in skip and b[1]<H*0.5 and (b[2]-b[0])>200: title=d
  if t=='View Details' and vd<0: vd=b[1]
  if t=='Continue Watching' and cw<0: cw=b[1]
print('%s\t%d\t%d\t%d'%((title or '-').replace('\t',' ')[:90],vd,cw,1 if title and raw.search(title) else 0))
P
}
# the lookup goes to fixture Slow first (9 s answer, 5 s per-add-on timeout) and then fixture A, so the swap lands
# >=5 s after first paint and the raw page can be found before it
swappass(){ local ps=$1 k i prev= cur t0; anim0 $2; setaddons "slow a" ""; setmeta true; setcat heroAutoScrollEnabled=false; heroclear; adb logcat -c
  launch 2; t0=$(date +%s); totop; waitfor "View Details" 20 >/dev/null; s r3b_swap_${ps}_t0; echo "SWAP $ps start sample: $(sample)" >> $L
  # find a page still showing a raw extension title (max 6 swipes); it is the item we watch
  for k in 1 2 3 4 5 6; do cur=$(sample); [ "$(echo "$cur" | cut -f4)" = 1 ] && break
    adb shell input swipe $((W*85/100)) $((H*28/100)) $((W*12/100)) $((H*28/100)) 500; sleep 2; done
  echo "SWAP $ps watch t=$(( $(date +%s)-t0 ))s '$(echo "$cur" | cut -f1)' raw=$(echo "$cur" | cut -f4)" | tee -a $L
  : > /tmp/sw_$ps.tsv; adb exec-out screencap -p > /tmp/sw_prev.png
  for i in $(seq 1 30); do cur=$(sample); echo "$(( $(date +%s)-t0 ))	$cur" >> /tmp/sw_$ps.tsv
    if [ -n "$prev" ] && [ "$(echo "$cur" | cut -f1)" != "$(echo "$prev" | cut -f1)" ] && [ ! -f $O/r3b_swap_${ps}_after.png ]; then
      cp /tmp/sw_prev.png $O/r3b_swap_${ps}_before.png; s r3b_swap_${ps}_after; sleep 4; s r3b_swap_${ps}_after_settled; fi
    adb exec-out screencap -p > /tmp/sw_prev.png; prev=$cur; sleep 1; done
  cp /tmp/sw_$ps.tsv $O/r3b_swap_$ps.tsv; s r3b_swap_${ps}_end; anr
  python3 - /tmp/sw_$ps.tsv $ps $DN <<'P' | tee -a $L
import sys; rows=[l.rstrip('\n').split('\t') for l in open(sys.argv[1]) if l.strip()]; dn=int(sys.argv[3])
titles=[r[1] for r in rows]; ch=[i for i in range(1,len(rows)) if titles[i]!=titles[i-1]]
vd=[int(r[2]) for r in rows if int(r[2])>=0]; cw=[int(r[3]) for r in rows if int(r[3])>=0]
dv=(max(vd)-min(vd)) if vd else -1; dc=(max(cw)-min(cw)) if cw else -1
if not ch: v='NO-SWAP'
elif len(ch)>1: v='PAGE-MOVED'   # more than one title change: auto-advance or a second item, not one swap
else: v='PASS' if dc==0 and 0<=dv<=4*dn/160 else 'JUMP'
print('SWAPCHECK pass=%s verdict=%s samples=%d changes=%d first_change_t=%ss from=[%s] to=[%s] view_details_dy_px=%d continue_watching_dy_px=%d'%(sys.argv[2],v,len(rows),len(ch),rows[ch[0]][0] if ch else '-',titles[ch[0]-1][:60] if ch else '-',titles[ch[0]][:60] if ch else '-',dv,dc))
P
  grep -q "SWAPCHECK pass=$ps verdict=PASS" $L || { MISS=$((MISS+1)); echo "SWAP $ps NOT PROVEN" | tee -a $L; }
  diag "CloudStreamHeroMeta|CloudStreamAddonMeta" 6 >> $L; }
swappass anim 1; swappass reduced 0; anim0 1
mclean
