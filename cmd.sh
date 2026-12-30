. /tmp/w/cmd/lib.sh
ui cur >/dev/null; tapx "Profile" cur 3
ui cur | grep -vE "^'' View" | head -30; shot p1
