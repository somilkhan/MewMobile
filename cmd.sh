. /tmp/w/cmd/lib.sh
shot m2; ui m2 | head -20
adb logcat -d | grep -iE "mpv|NuvioPlayer" | tail -25 | cut -c1-300
