# REPRO #2 (Mew hero selected, so the hero page also shows knob rows) of Studio "Hero banner" crash with the unfixed surfaces tip (768de2c06, stable-key APK run 53096271748).
# A) default harness GPU (swiftshader_indirect), small 720x1280/320; B) if the emulator dies, relaunch with -gpu guest and repeat.
ODIR=design_20270102/repro_768de2c06_marquee; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh; source /tmp/w/cmd/sz.sh; source /tmp/w/cmd/elib.sh
rev; echo "emulator cmdline: $(ps -o args= -p $(pgrep -f qemu-system | head -1) | grep -o -- '-gpu [a-z_]*')"
adb shell wm size 720x1280; adb shell wm density 320; sleep 2; geom
adb shell pm disable-user --user 0 com.google.android.apps.nexuslauncher >/dev/null 2>&1
ver
sethero true; setp hero.style=marquee >/dev/null
monstart
attempt(){ tag=$1; logstart $tag; adb logcat -c; launch 4; waitfor "Home source" 60 >/dev/null; sleep 8; s ${tag}_home
  tostudio; sleep 3; s ${tag}_hub; echo "-- $tag hub meminfo"; adb shell dumpsys meminfo $P | grep -E "TOTAL PSS|Graphics|GL mtrack|EGL mtrack|Native Heap"
  findup 'text="Hero banner"' 6; tq "Hero banner" 200; echo "$tag hero page tapped $(date +%T)"
  for k in 1 2 3 4 5 6; do sleep 3; alive || { echo "$tag DEVICE GONE after $((k*3)) s $(date +%T)"; break; }; done
  if alive; then s ${tag}_hero_page; echo "-- $tag hero meminfo"; adb shell dumpsys meminfo $P | grep -E "TOTAL PSS|Graphics|GL mtrack|EGL mtrack|Native Heap"; gfx
    for k in 1 2 3; do up; sleep 2; done; alive && s ${tag}_hero_page_scrolled; fi
  logstop $tag; alive && fatal; }
attempt A_swiftshader
alive && { tq "Mew Studio" 0 >/dev/null; for k in 1 2 3 4; do up; sleep 2; alive || { echo "GONE while scrolling knobs $k"; break; }; done; alive && { s A_knobs; gfx; }; }
if ! alive; then echo "== host emulator log tail"; tail -20 /tmp/emulator.log; dmesg 2>/dev/null | tail -5
  rev guest 4096; adb shell wm size 720x1280; adb shell wm density 320; sleep 2; attempt B_guest; fi
monstop; free -m
