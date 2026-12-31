source /tmp/w/cmd/dlib.sh
for o in minimal_underline:Docked_bar side_rail:Side_rail orb:Orb; do
  hs nav.style=${o%%:*}; s nav_${o#*:}
done
sethero false; hs nav.style=classic hero.style=classic; s hero_01_Off
sethero false; hs hero.style=marquee; s hero_11_ShowHeroOFF_plus_Cinematic
sethero true
adb logcat -c
setp hero.style=mosaic >/dev/null 2>&1; launch 4; waitfor "Home source" 45 >/dev/null; sleep 8; adb shell dumpsys meminfo $P | grep -E "TOTAL|Graphics" | head -3; up3; sleep 3; up3; s hero_10_Mosaic
adb shell dumpsys meminfo $P | grep -E "TOTAL|Graphics" | head -3
adb logcat -d | grep -iE "FATAL|AndroidRuntime|lowmemory|lmkd|OutOfMemory" | tail -20
