curl -s -m 20 -A "Mozilla/5.0" -o /dev/null -D - "https://dl.fastdlserver.site/?id=dWNENkhmZXFQYXZWZWljS2R2eFN1eDVnV21Wa2h3ZUJCdms3OVFvTXhySWJtWXVXSlBWZlZlOWtmaEFNTWRyTA==&type=file" | grep -iE "^HTTP|^location"
curl -sL -m 20 -o /tmp/g.html -w "%{http_code} %{url_effective}\n" https://gdflix.dev/file/5GlRs7fTEIXjSX5; grep -c "DIRECT SERVER" /tmp/g.html
adb shell "curl -s -m 20 -o /dev/null -D - 'https://dl.fastdlserver.site/?id=dWNENkhmZXFQYXZWZWljS2R2eFN1eDVnV21Wa2h3ZUJCdms3OVFvTXhySWJtWXVXSlBWZlZlOWtmaEFNTWRyTA==&type=file'" 2>&1 | grep -iE "^HTTP|^location" 
