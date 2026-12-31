ODIR=job3_1.1.0; source /tmp/w/cmd/qlib.sh; mkdir -p $O
revive
adb shell am force-stop $P; inst 52951807844 | tail -2; adb shell dumpsys package $P | grep -m1 versionName
adb logcat -c; launch 4; waitfor "Home source" 60 >/dev/null; sleep 20; totop; sleep 3; s 01_home_default; dump; grep -c 'View Details' u.xml
hub; totop; s 02_hub; texts 20
for st in split_spotlight:PosterCard peek_carousel:Carousel3D marquee:Cinematic; do hs hero.style=${st%%:*} >/dev/null; s 03_home_hero_${st#*:}; done
setp hero.style=classic >/dev/null 2>&1
dd(){ hs details.hero=$1 >/dev/null; dump; if grep -q 'text="View Details"' u.xml; then tapx "View Details"; else tapx "Open details for" 0; fi; waitfor 'Cast\|Play\|Resume' 45 >/dev/null; sleep 6; s 04_details_$2; }
dd poster_split PosterSplit; setp details.hero=classic >/dev/null 2>&1
adb logcat -d | grep -c "FATAL EXCEPTION"
