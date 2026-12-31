source /tmp/w/cmd/lib.sh
D=/tmp/w/out/studio_settings; mkdir -p $D
s(){ adb exec-out screencap -p > $D/$1.png; echo "shot $1"; }
tapx "Reset look to default"; sleep 2; s 09_reset_dialog; texts 12 | cut -c1-70
dump; b=$(grep -o 'text="Reset[^"]*"' u.xml | tail -1 | sed 's/text="//;s/"$//'); echo "confirm=$b"; tapx "$b" 1 || true; sleep 2
s 09_after_reset; texts 30 | cut -c1-60
