source /tmp/w/cmd/lib.sh
tapx "English"; sleep 3; shot cc2; dump; grep -o 'text="[^"]\+"' u.xml | head -40 | cut -c1-100
