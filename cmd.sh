ODIR=qa_20270101/pr104; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh; source /tmp/w/cmd/sz.sh
revive; geom
tq "Search"; sleep 2; dump; grep -q EditText u.xml || { tq "Search" 0; sleep 2; }; search "Inception"; sleep 25; s 02_search; dump; grep -o 'text="[^"]*· [^"]*"' u.xml
rowcard "MoviesDrive · CloudStream"; sleep 20; s 03_details; lst 30
