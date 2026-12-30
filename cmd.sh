source /tmp/w/cmd/lib.sh
tapx "Interstellar (2014) Dual Audio [Hindi-English] Movie 480p | 720p | 1080p | 2160p BluRay ESub" ; sleep 15; texts 12; shot bd
adb logcat -c; tapx "Play"
for i in $(seq 1 10); do sleep 9; adb exec-out screencap -p > b$i.png; done
adb logcat -d -v time | grep -aE "cs-load-links-(result|summary)|NuvioPlayerDiag|onPlaybackStateChanged|PlaybackException|ERROR_CODE|403" | cut -c1-400 | head -30
