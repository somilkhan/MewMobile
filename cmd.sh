. /tmp/w/cmd/lib.sh
adb logcat -d | grep -iE "khd|CloudStreamRuntime|CloudStreamPlugin|plugin load|registered" | grep -v "	at " | tail -20 | cut -c1-300
adb shell run-as com.mew.mobile.debug ls -R files 2>/dev/null | grep -iE "khd|cs3" | head
adb logcat -d -b crash | tail -5
