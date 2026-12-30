U="$(cat /tmp/w/cmd/url.txt | sed 's/\.$//; s/ /%20/g; s/\[/%5B/g; s/\]/%5D/g')"
echo "$U"
UA="Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/149.0.0.0 Safari/537.36"
for h in "" "User-Agent: $UA"; do curl -s -o /dev/null -r 0-1000 -w "code=%{http_code} ct=%{content_type}\n" -H "$h" "$U"; done
curl -s -r 0-300 -H "User-Agent: $UA" "$U" | head -c 300; echo
