. /tmp/w/cmd/lib.sh
tap 540 705 3
ui cur | head -20
tapt "libmpv" cur 2 || tapt "MPV" cur 2
ui cur | sed -n 1,12p
