. /tmp/w/cmd/lib.sh
for i in 1 2 3 4 5 6; do shot s$i; ui s$i | grep -E "TextView" | head -6 | tr '\n' '|'; echo; sleep 4; done
