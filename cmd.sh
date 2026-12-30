. /tmp/w/cmd/lib.sh
adb logcat -d | grep -iE "404|repo.json|plugins.json|phisher" | tail -15
ui cur >/dev/null; tapx "Cancel" cur 2
ui cur >/dev/null; tapx "Repository management" cur 3
ui cur >/dev/null; tapx "Add repository" cur 3
adb shell input tap 540 2026; sleep 1
adb shell input text "https://raw.githubusercontent.com/Faisal0786/Desi/main/repo.json"; sleep 1
ui cur >/dev/null; tapx "Add repository" cur 10
ui cur | head -25
