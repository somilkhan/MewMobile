ODIR=qa_20270101/sizes; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh; source /tmp/w/cmd/sz.sh
revive
dump; tapx "Close mini player"; sleep 1
adb shell wm size 720x1280; adb shell wm density 320; sleep 3; geom
hh hero.style=classic hero.height=variant_default; s 360_01_home_default; clip
for st in editorial:Spotlight marquee:Cinematic filmstrip:Filmstrip; do hh hero.style=${st%%:*} hero.height=variant_default; s 360_02_home_${st#*:}; sleep 7; s 360_02_home_${st#*:}_b; done
hh hero.style=editorial hero.height=short; s 360_03_spot_short; sleep 7; s 360_03_spot_short_b; sleep 7; s 360_03_spot_short_c; dump; clip
hh hero.style=classic hero.height=variant_default; tq "View Details"; sleep 10; s 360_04_details; dump; clip; up; s 360_04_details_scrolled
tostudio; s 360_05_studio_hub; dump; clip; up; s 360_05_studio_hub_b
toprof; findup 'text="Playback"' 6; tq "Playback" 150; sleep 3; s 360_06_settings_playback; dump; clip
adb logcat -d | grep -c "FATAL EXCEPTION"
