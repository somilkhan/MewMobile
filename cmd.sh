ODIR=design_20270101/surfaces/v3; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh; source /tmp/w/cmd/sz.sh
revive; adb shell wm size 720x1280; adb shell wm density 320; sleep 3; geom
adb shell pm disable-user --user 0 com.google.android.apps.nexuslauncher >/dev/null 2>&1; adb shell input keyevent 4
had=$(adb shell pm list packages | grep -c $P); inst 53072710884; [ "$had" = 0 ] && restore
adb shell dumpsys package $P | grep -m2 "versionName\|lastUpdateTime"
adb shell dumpsys package $P | grep -m1 versionName; adb logcat -c
homecard(){ dump; y=$(python3 -c "
import re;s=open('u.xml').read()
ys=[int(m.group(2)) for m in re.finditer(r'text=\"Home\"[^>]*bounds=\"\[(\d+),(\d+)',s) if 180<int(m.group(2))<1000]
print(min(ys) if ys else 600)"); adb shell input tap 140 $((y+250)); }
anr(){ dump; grep -q "isn.t responding" u.xml && { tapx "Wait" >/dev/null; echo ANR-wait; }; }
for h in poster_split immersive_sheet color_field magazine; do
  adb get-state >/dev/null 2>&1 || { revive; echo REVIVED; }
  setp details.hero=$h >/dev/null; launch 4; waitfor "Home source" 45 >/dev/null; sleep 6; anr; homecard
  waitfor 'CloudStream' 40 >/dev/null; sleep 5; anr; s cs_$h; up; sleep 1; s cs_${h}_2
  adb shell am start -a android.intent.action.VIEW -d "nuvio://tmdb/series/1396" $P >/dev/null; sleep 14; anr; s tm_$h
done
setp details.hero=classic >/dev/null
for c in meta_line caption_overlay backdrop_title art_only; do adb get-state >/dev/null 2>&1 || revive; hs cards.style=$c >/dev/null; anr; up; sleep 2; s card_$c; done
setp cards.style=classic >/dev/null
echo FATAL=$(adb logcat -d | grep -c "FATAL EXCEPTION"); adb logcat -d | grep -A8 "FATAL EXCEPTION" | head -30
