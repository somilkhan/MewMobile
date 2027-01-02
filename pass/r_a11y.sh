# Retest: 130 % Studio hub only (run 53238513791 phone/small: tap landed on the floating nav and opened Search)
source /tmp/w/cmd/pass/rlib.sh
adb shell settings put system font_scale 1.3; echo "FONTSCALE $(adb shell settings get system font_scale)" >> $L; setp hero.style=classic nav.style=classic >/dev/null; legacy default
home0 6; tostudio; sv r3_font130_hub "Mew Studio"; herotxt r3_font130_hub; up; s r3_font130_hub_2
adb shell settings put system font_scale 1.0
