ODIR=job3_1.1.0; source /tmp/w/cmd/qlib.sh
revive
adb shell am force-stop $P; launch 4; waitfor "Home source" 60 >/dev/null; sleep 4
tapx "Search"; sleep 2; tapx "Search" 0; sleep 2; search "Avengers Doomsday"; sleep 20
adb shell input tap 205 900; waitfor 'Play\|Resume' 40 >/dev/null; sleep 8
adb logcat -c; tapx "Start from beginning" >/dev/null || tapx "Play" || tapx "Resume"; sleep 60
pid=$(adb shell pidof $P)
adb logcat -d --pid=$pid | grep -v "chatty\|EGL\|OpenGL\|Choreographer\|gralloc\|HostConnection\|ViewRoot\|InsetsController\|ImeTracker\|Compatibility\|Ranging" | grep -iE "mew|nuvio|fallback|source|player|exo|http|prepare|cloudstream|error" | cut -c1-260 | tail -150
