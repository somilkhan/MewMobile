ODIR=design_20270101/surfaces/base; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh; source /tmp/w/cmd/sz.sh
revive; geom
adb shell pm list packages | grep -q $P || { inst 53059780446; restore; }
dd(){ hs details.hero=$1 >/dev/null; dump; if grep -q 'text="View Details"' u.xml; then tapx "View Details"; else tapx "Open details for" 0; fi; waitfor 'CloudStream\|Movie Details\|Series Details\|Cast' 40 >/dev/null; sleep 4; s det_$1; }
for h in poster_split immersive_sheet gallery fixed_backdrop color_field magazine; do dd $h; done
setp details.hero=classic >/dev/null
echo FATAL=$(adb logcat -d | grep -c "FATAL EXCEPTION")
