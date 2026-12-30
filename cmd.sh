. /tmp/w/cmd/lib.sh
adb shell input tap 938 1777; sleep 1
adb shell input tap 540 1775; sleep 1
for c in "https://raw.githubuser" "content.com/Faisal0786" "/Desi/main/repo.json"; do adb shell input text "$c"; sleep 1.5; done
adb shell input keyevent 111; sleep 1
grep -o 'text="https[^"]*"' cur.xml >/dev/null; ui cur | grep EditText
adb shell input tap 540 2017; sleep 10
ui cur | head -45; shot r160
