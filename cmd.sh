source /tmp/w/cmd/lib.sh
D=/tmp/w/out/studio_settings; mkdir -p $D
s(){ adb exec-out screencap -p > $D/$1.png; echo "shot $1"; }
tapx "Hero banner"; sleep 3; s 05_hero_compact; texts 40 | cut -c1-70
