U="$(cat /tmp/w/cmd/url.txt | sed 's/\.$//; s/ /%20/g')"
for i in 1 2 3 4 5 6; do for ua in "libmpv" "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/149.0.0.0 Safari/537.36"; do printf "%s " "$(curl -s -o /dev/null -r 0-100 -w '%{http_code}' -A "$ua" "$U")"; done; echo; sleep 1; done
