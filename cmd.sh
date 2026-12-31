ODIR=qa_20270101/polish3; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh; source /tmp/w/cmd/sz.sh
revive
adb shell dumpsys window | grep -E "mCurrentRotation|mRotation=" | head -2; s 06_details_later
adb shell wm size 720x1280; adb shell wm density 320; sleep 2; geom
hh hero.style=marquee hero.height=variant_default; s 360_10_cinematic; sleep 6; s 360_10_cinematic_b
dump; python3 - <<'P'
import re;s=open('u.xml').read()
for n in re.findall(r'<node [^>]*>',s):
  b=re.search(r'bounds="([^"]*)"',n).group(1); y=int(re.findall(r'\d+',b)[1])
  t=re.search(r' text="([^"]*)"',n).group(1); d=re.search(r'content-desc="([^"]*)"',n).group(1)
  if y<1000 and (t or d): print(repr(t[:40]),repr(d[:40]),b)
P
plus=$(grep -o 'content-desc="[^"]*\(ibrary\|atchlist\|Add\)[^"]*"[^>]*bounds="[^"]*"' u.xml | head -1); echo "PLUS=$plus"
b=$(echo "$plus" | grep -o 'bounds="[^"]*"' | grep -o '[0-9]\+' | tr '\n' ' '); set -- $b
if [ -n "$1" ]; then adb shell input tap $((($1+$3)/2)) $((($2+$4)/2)); sleep 1; s 360_11_plus_tap; dump; grep -o 'text="[^"]\+"' u.xml | head -8; sleep 3; s 360_11_plus_after; fi
hh hero.style=editorial hero.height=variant_default; s 360_12_spot; dump; grep -o 'text="[^"]\{30,\}"' u.xml | head -4
adb shell wm size 1600x2560; adb shell wm density 320; sleep 2; geom
hh hero.style=editorial hero.height=variant_default; s tab_13_spot; sleep 6; s tab_13_spot_b
adb shell wm size reset; adb shell wm density reset; geom
echo FATAL=$(adb logcat -d | grep -c "FATAL EXCEPTION")
