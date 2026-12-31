source /tmp/w/cmd/lib.sh
adb shell settings put secure immersive_mode_confirmations confirmed
tapx "Got it"; sleep 1
adb logcat -d -v time | grep -a "02:5[23]:" | awk '$2>="02:52:57" && $2<="02:53:18"' | grep -avE "\tat |Choreographer|OpenGLRenderer|EGL_emu|gralloc" | cut -c1-240 | grep -aiE "player|exo|media|failover|mew|codec|hls|timeout|first" | head -70
