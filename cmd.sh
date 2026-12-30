. /tmp/w/cmd/lib.sh
grep -o 'checkable="true" checked="[a-z]*"[^>]*bounds="\[838,2017\]' cur.xml
ui cur >/dev/null; tapx "Extensions" cur 2
ui cur | grep -iE "hidden|NSFW|Change|All'|18" | head
ui cur >/dev/null; tapx "Repositories" cur 2
adb shell input swipe 540 1900 540 1100 400; sleep 1
adb shell input tap 906 2059; sleep 3
ui cur | grep -E "CXXX|extensions ·" ; grep -o 'checkable="true" checked="[a-z]*"[^>]*bounds="\[838,20[0-9][0-9]\]' cur.xml
ui cur >/dev/null; tapx "Extensions" cur 2
ui cur | grep -E "'All'|'[0-9]+'|18|NSFW" | head -8; shot r170
