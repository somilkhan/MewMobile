source /tmp/w/cmd/lib.sh
search "Breaking Bad"; sleep 5; waitfor "CineStream" 60; sleep 15; dump; grep -o 'text="Breaking[^"]*"\|text="[A-Za-z]* · CloudStream"' u.xml | head -12; shot bbs
