# Retest: tablet Classic CloudStream details. The "via X · CloudStream" badge is a list item below Classic's
# full-height tablet hero (run 53238513791 cs_classic_2 shows it after one scroll); assert it after scrolling.
source /tmp/w/cmd/pass/rlib.sh
setp hero.style=classic rows.style=classic cards.style=classic nav.style=classic details.hero=classic >/dev/null; legacy default; sete cinematicDetailHeaderEnabled=false >/dev/null
home0 5; homecard2; waitplay 300; sleep 3; sv r3_cs_classic 'content-desc="Back"' 'text="(Play|Resume)'; herotxt r3_cs_classic
scrollto 'CloudStream' 3; sv r3_cs_classic_2 'content-desc="Back"' 'via [^"]*CloudStream'; dump; grep -o 'text="via [^"]*"' u.xml | head -1 | sed 's/^/VIA r3_cs_classic /' >> $L
