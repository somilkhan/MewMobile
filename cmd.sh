source /tmp/w/cmd/qlib.sh; M=$O/mosaic; mkdir -p $M
revive
adb shell am force-stop $P; inst 52946945382 | tail -1
setp hero.style=mosaic >/dev/null 2>&1
adb logcat -c; adb logcat -b all -v time > /tmp/mos_logcat.txt 2>&1 &
LP=$!; : > /tmp/emu_mark; wc -l < /tmp/emulator.log > /tmp/emu_lines 2>/dev/null
launch 4; waitfor "Home source" 45 >/dev/null; sleep 3; totop; echo totop-done; adb exec-out screencap -p > $M/mosaic_top.png
for i in $(seq 1 30); do sleep 3; adb get-state >/dev/null 2>&1 || { echo "ADB GONE at $((i*3))s"; break; }; done
pgrep -f qemu-system >/dev/null && echo qemu-alive || echo qemu-DEAD
adb get-state 2>&1; adb shell pidof $P; adb exec-out screencap -p > $M/mosaic_screen.png 2>/dev/null
kill $LP 2>/dev/null
grep -aE "AndroidRuntime|FATAL|ANR in|am_anr|am_crash|Fatal signal|SIGSEGV|SIGABRT|libc  |DEBUG   |lowmemorykiller|OutOfMemory|RenderThread|gralloc|EGL|goldfish|vulkan|skia" /tmp/mos_logcat.txt | cut -c1-260 | tail -60 > $M/mosaic_filtered.txt
tail -300 /tmp/mos_logcat.txt | cut -c1-300 > $M/mosaic_logcat_tail.txt
tail -n +$(( $(cat /tmp/emu_lines 2>/dev/null || echo 0) + 1 )) /tmp/emulator.log 2>/dev/null | tail -80 | cut -c1-300 > $M/emulator_log_tail.txt
ls -la /tmp/emulator.log; cat /tmp/emu-restarts.log 2>/dev/null | tail -3; dmesg 2>/dev/null | grep -iE "oom|killed process|qemu" | tail -5
echo ---filtered; cat $M/mosaic_filtered.txt | tail -40; echo ---emu; tail -30 $M/emulator_log_tail.txt
revive
adb logcat -b crash -d | tail -40 | cut -c1-250 > $M/crash_buffer_after.txt; echo ---crashbuf; cat $M/crash_buffer_after.txt | tail -20
setp hero.style=classic >/dev/null 2>&1; echo reset-classic
