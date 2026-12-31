source /tmp/w/cmd/dlib.sh
page "Navigation"; pick "Classic"; texts 3
page "Rows &amp; cards"; pick "Classic"; dump; grep -o 'content-desc="[^"]*, [0-9] of [68]"' u.xml
n=0
for o in "Off" "Mew banner" "Cinematic"; do
  n=$((n+1)); page "Hero banner"; pick "$o"; home; f=hero_$(printf %02d $n)_$(echo $o | tr ' ' '_'); s $f
done
