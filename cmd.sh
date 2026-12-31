source /tmp/w/cmd/lib.sh
adb shell input keyevent 4; sleep 2; adb shell input keyevent 4; sleep 2; adb shell input keyevent 4; sleep 2
dump; grep -q 'text="Search movies' u.xml || { tapx "Search" 0; sleep 3; }
tapx "MoviesDrive"; sleep 3; tapx "CineStream"; sleep 3
search "Breaking Bad"; sleep 5; waitfor "Breaking Bad" 60; grep -o 'text="Breaking[^"]*"' u.xml | head -5; shot bbs
tapx "Breaking Bad"; waitfor 'Season' 60; texts 40 | cut -c1-120; shot bbd
