. /tmp/w/cmd/lib.sh
tap 540 705 3
ui cur | grep -E "ExoPlayer|libmpv|Auto" | head
tapx "ExoPlayer" cur 2
ui cur | grep -A1 "Playback Engine"
