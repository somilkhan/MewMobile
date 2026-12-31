ODIR=qa_20270101/sizes; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh; source /tmp/w/cmd/sz.sh
revive
geom; hh hero.style=classic hero.height=variant_default; sleep 10; s 360_01_home_default_wait; dump; grep -o 'content-desc="[^"]*logo[^"]*"' u.xml | head -3
# D: large font at 360dp
adb shell settings put system font_scale 1.3; sleep 2; launch 3; sleep 6
tostudio; s 360f_05_hub; dump; clip; findup 'text="Hero banner"' 4; tq "Hero banner"; sleep 4; s 360f_07_heropage; up; s 360f_07_heropage_b; up; s 360f_07_heropage_c; dump; clip
adb shell settings put system font_scale 1.0
adb shell wm size 1600x2560; adb shell wm density 320; sleep 4; geom
hh hero.style=classic; s tab_01_home_default; clip
hh hero.style=editorial; s tab_02_home_Spotlight
hh hero.style=marquee; s tab_02_home_Cinematic
hh hero.style=classic; tq "View Details"; sleep 10; s tab_04_details; dump; clip
tostudio; s tab_05_studio_hub; dump; clip
toprof; findup 'text="Playback"' 6; tq "Playback" 150; sleep 3; s tab_06_settings_playback
adb shell wm size reset; adb shell wm density reset; geom
adb logcat -d | grep -c "FATAL EXCEPTION"
