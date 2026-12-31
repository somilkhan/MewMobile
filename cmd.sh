source /tmp/w/cmd/qlib.sh
adb get-state; cat /tmp/emu-restarts.log 2>/dev/null | tail -2
adb logcat -c
hs hero.style=mosaic >/dev/null; s 46_home_hero_Mosaic; adb shell dumpsys meminfo $P | grep -E "TOTAL PSS|Graphics:" | head -2
adb logcat -d | grep -E "FATAL EXCEPTION|lowmemory|OutOfMemory" | tail -3
setp hero.style=classic nav.style=classic >/dev/null 2>&1
dd(){ hs details.hero=$1 details.body=${3:-classic} >/dev/null; dump; if grep -q 'text="View Details"' u.xml; then tapx "View Details"; else tapx "Interstellar" >/dev/null || tapx "Open details for" 0; fi; waitfor 'Cast\|Overview\|More like\|Play' 45 >/dev/null; sleep 6; s 50_details_$2; adb shell input swipe 540 1700 540 900 400; sleep 2; s 50_details_$2_scrolled; }
for d in classic:Default poster_split:PosterSplit immersive_sheet:ImmersiveSheet compact_banner:CompactBanner centred_logo:CentredLogo gallery:Gallery fixed_backdrop:FixedBackdrop color_field:ColorField magazine:Magazine; do dd ${d%%:*} ${d#*:}; done
adb logcat -d | grep -E "FATAL EXCEPTION" -A5 | tail -8
