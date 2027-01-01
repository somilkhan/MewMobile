ODIR=design_20270101/surfaces/base; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh; source /tmp/w/cmd/sz.sh
revive; geom
dd(){ hs details.hero=$1 >/dev/null; dump; if grep -q 'text="View Details"' u.xml; then tapx "View Details"; else tapx "Open details for" 0; fi; waitfor 'CloudStream\|Movie Details\|Series Details\|Cast' 45 >/dev/null; sleep 5; s det_$1; adb shell input swipe 540 1700 540 1000 400; sleep 2; s det_$1_scroll; }
for h in classic poster_split immersive_sheet compact_banner centred_logo gallery fixed_backdrop color_field magazine; do dd $h; done
hs details.hero=classic cards.style=ambient >/dev/null; adb shell input swipe 540 1800 540 1000 400; sleep 3; s cards_ambient
hs cards.style=meta_line >/dev/null; adb shell input swipe 540 1800 540 1000 400; sleep 3; s cards_meta_line
hs cards.style=caption_strip >/dev/null; adb shell input swipe 540 1800 540 1000 400; sleep 3; s cards_caption_strip
hs cards.style=classic nav.style=minimal_underline >/dev/null; s nav_minimal_underline
hs nav.style=profile_end >/dev/null; s nav_profile_end
setp nav.style=classic >/dev/null
echo FATAL=$(adb logcat -d | grep -c "FATAL EXCEPTION")
