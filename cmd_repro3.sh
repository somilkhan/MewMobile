# REPRO #3: crash-fix APK (surfaces e5cd3eb5b, stable-key run 53126134287) with Marquee selected, default harness GPU
# (swiftshader_indirect), small 720x1280/320 — does the app fix alone keep the emulator alive on Studio > Hero banner?
ODIR=design_20270102/repro_e5cd3eb5b_marquee; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh; source /tmp/w/cmd/sz.sh; source /tmp/w/cmd/elib.sh
echo "relaunch on swiftshader_indirect $(date +%T)"; rm -f /tmp/w/cmd/gpu; adb emu kill >/dev/null 2>&1; sleep 5; pkill -9 -f qemu-system; sleep 3
rev swiftshader_indirect 4096; echo "emulator cmdline: $(ps -o args= -p $(pgrep -f qemu-system | head -1) | grep -o -- '-gpu [a-z_]*')"
inst 53126134287
adb shell wm size 720x1280; adb shell wm density 320; sleep 2; geom
adb shell pm disable-user --user 0 com.google.android.apps.nexuslauncher >/dev/null 2>&1
ver
sethero true; setp hero.style=marquee >/dev/null
monstart
attempt(){ tag=$1; logstart $tag; adb logcat -c; launch 4; waitfor "Home source" 60 >/dev/null; sleep 8; s ${tag}_home
  tostudio; sleep 3; s ${tag}_hub; echo "-- $tag hub meminfo"; adb shell dumpsys meminfo $P | grep -E "TOTAL PSS|Graphics|GL mtrack|EGL mtrack|Native Heap"
  findup 'text="Hero banner"' 6; tq "Hero banner" 200; echo "$tag hero page tapped $(date +%T)"
  for k in 1 2 3 4 5 6 7 8 9 10; do sleep 3; alive || { echo "$tag DEVICE GONE after $((k*3)) s $(date +%T)"; break; }; done
  if alive; then s ${tag}_hero_page; echo "-- $tag hero meminfo"; adb shell dumpsys meminfo $P | grep -E "TOTAL PSS|Graphics|GL mtrack|EGL mtrack|Native Heap"; gfx
    for k in 1 2 3 4 5 6; do up; sleep 2; alive || { echo "GONE while scrolling knobs $k"; break; }; done; alive && { s ${tag}_hero_page_scrolled; gfx; }; fi
  logstop $tag; alive && fatal; }
attempt A_swiftshader_fixed
alive && { for k in 1 2 3; do dn; sleep 2; done; tq "Next style" 0 >/dev/null; sleep 4; alive && s A_next_style; tq "Next style" 0 >/dev/null; sleep 4; alive && s A_next_style2; }
alive && echo "RESULT: emulator alive on swiftshader_indirect with the fix" || { echo "RESULT: emulator died on swiftshader_indirect even with the fix"; tail -20 /tmp/emulator.log; }
monstop; free -m
