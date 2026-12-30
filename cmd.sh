U="$(cat /tmp/w/cmd/url.txt | sed 's/\.$//; s/ /%20/g; s/\[/%5B/g; s/\]/%5D/g')"
UA="Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/149.0.0.0 Safari/537.36"
FF="Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:144.0) Gecko/20100101 Firefox/144.0"
for i in 1 2 3; do for h in "X-None: 1" "User-Agent: $UA" "User-Agent: $FF" "User-Agent: ExoPlayer"; do echo "$h -> $(curl -s -o /dev/null -r 0-1000 -w '%{http_code}' -H "$h" "$U")"; sleep 1; done; done
curl -s -r 0-100 -D - -o /dev/null -H "User-Agent: $UA" "$U" | head -20
