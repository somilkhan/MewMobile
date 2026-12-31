ODIR=qa_20270101/polish; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh; source /tmp/w/cmd/sz.sh
revive
geom; adb shell settings get system font_scale
hh hero.style=classic meta.scope=both meta.layout=classic; sleep 8; s 40_E_home_classic_default
hh hero.style=classic meta.scope=details_only meta.layout=chip_row; sleep 6; s 41_C_home_detailsonly
tostudio; findup 'text="Hero banner"' 4; tq "Hero banner"; sleep 4; findup 'Live Preview' 6; up; sleep 2; s 42_C_studio_preview_detailsonly
hh hero.style=classic meta.scope=both meta.layout=chip_row; sleep 6; s 43_C_home_both_chip
tostudio; findup 'text="Hero banner"' 4; tq "Hero banner"; sleep 4; findup 'Live Preview' 6; up; sleep 2; s 44_C_studio_preview_both_chip
setp meta.scope=both meta.layout=classic >/dev/null 2>&1; launch 4; waitfor "Home source" 50 >/dev/null
toprof; findup 'text="Appearance"' 4; tq "Appearance" 150; sleep 3; s 45_appearance; dump; grep -o 'text="[^"]*"' u.xml | head -30
