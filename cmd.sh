source /tmp/w/cmd/lib.sh
search "Breaking Bad"; sleep 3; adb shell input keyevent 111; sleep 25; dump; grep -o 'text="Breaking Bad[^"]*"' u.xml | head -3
tapx "Breaking Bad" 1; sleep 15; waitfor 'Season' 60; sleep 3; texts 60 | cut -c1-110; shot bbd
