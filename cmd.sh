. /tmp/w/cmd/lib.sh
ui cur >/dev/null; tapx "Back" cur 2
ui cur >/dev/null; tapx "Repositories" cur 2
ui cur >/dev/null; tapx "Repository actions for CXXX" cur 2
ui cur | grep -vE "^'' View" | head -12
ui cur >/dev/null; tapt "Remove" cur 2
ui cur | grep -vE "^'' View" | grep -iE "remove|confirm|cancel" | head
ui cur >/dev/null; tapx "Remove" cur 3
ui cur | grep -E "CS3 repositories|CXXX"
