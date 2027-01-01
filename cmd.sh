ODIR=design_20270101/surfaces/v4b; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh; source /tmp/w/cmd/sz.sh
revive; adb shell wm size 720x1280; adb shell wm density 320; sleep 3; geom
adb shell pm disable-user --user 0 com.google.android.apps.nexuslauncher >/dev/null 2>&1; adb shell input keyevent 4
had=$(adb shell pm list packages | grep -c $P); inst 53090562308; [ "$had" = 0 ] && restore
adb shell dumpsys package $P | grep -m2 "versionName\|lastUpdateTime"
adb shell dumpsys package $P | grep -m1 versionName; adb logcat -c
homecard(){ dump; y=$(python3 -c "
import re;s=open('u.xml').read()
ys=[int(m.group(2)) for m in re.finditer(r'text=\"Home\"[^>]*bounds=\"\[(\d+),(\d+)',s) if 180<int(m.group(2))<1000]
print(min(ys) if ys else 600)"); adb shell input tap 140 $((y+250)); }
anr(){ dump; grep -q "isn.t responding" u.xml && { tapx "Wait" >/dev/null; echo ANR-wait; }; }
L=$O/lst.txt
for c in meta_line caption_overlay backdrop_title art_only; do adb get-state >/dev/null 2>&1 || revive; hs cards.style=$c >/dev/null; anr; up; up; sleep 2; s card_$c; done
setp cards.style=classic >/dev/null
for n in expanding_label split_search minimal_underline; do adb get-state >/dev/null 2>&1 || revive; hs nav.style=$n >/dev/null; anr; up; sleep 2; s nav_$n; done
# Studio hub with a non-default hero chosen, then page, then persistence after force-stop
setp nav.style=classic details.hero=poster_split >/dev/null; launch 4; waitfor "Home source" 45 >/dev/null; sleep 5; anr
tostudio; anr; s hub_1; echo "== hub" >>$L; lst 80 >>$L; up; s hub_2; lst 80 >>$L; up; s hub_3
tq "Details" 200; sleep 4; anr; s page_details_1; echo "== details page" >>$L; lst 80 >>$L; up; s page_details_2; up; s page_details_3; lst 80 >>$L
adb shell am force-stop $P; sleep 2; launch 4; waitfor "Home source" 45 >/dev/null; sleep 6; anr; tostudio; anr; s restart_hub_1
homeagain(){ adb shell am force-stop $P; launch 4; waitfor "Home source" 45 >/dev/null; sleep 6; anr; }
homeagain; homecard; waitfor 'CloudStream' 40 >/dev/null; sleep 5; s restart_details_poster_split
# reduced motion: system animator scale 0
adb shell settings put global animator_duration_scale 0; homeagain; homecard; sleep 8; s rm_details; adb shell input keyevent 4; sleep 2; s rm_home
adb shell settings put global animator_duration_scale 1
setp details.hero=classic >/dev/null
echo FATAL=$(adb logcat -d | grep -c "FATAL EXCEPTION"); adb logcat -d | grep -A8 "FATAL EXCEPTION" | head -30
