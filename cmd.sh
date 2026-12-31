source /tmp/w/cmd/lib.sh
tapx "Go back"; sleep 4; texts 6; adb shell input keyevent 4; sleep 3; texts 6
dump; grep -q 'text="Search movies' u.xml || { tapx "Search" 0; sleep 3; dump; grep -q 'text="Search movies' u.xml || { tapx "Search" 0; sleep 3; }; }
texts 6
