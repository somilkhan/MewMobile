# recover meta_row (8833c9700) output, attempt 2: search the reflog for the loop commit that holds res/design_20270102/8833c9700
exec > /tmp/rec.txt 2>&1
cd /tmp/w/out; git reflog -12; rm -rf /tmp/mr; mkdir -p /tmp/mr
for c in $(git reflog --format=%H -20); do git ls-tree -r --name-only $c | grep -q "design_20270102/8833c9700" && { echo "found in $c"; git ls-tree -r --name-only $c | grep -E "8833c9700|out_meta_row"; git archive $c $(git ls-tree -r --name-only $c | grep -E "res/.*8833c9700|res/out_meta_row" ) | tar -x -C /tmp/mr; break; }; done
ls /tmp/mw 2>/dev/null; find /tmp/w/out/res /tmp/mr -path '*8833c9700*' -o -name 'out_meta_row*' | head -60
git fetch -q --depth 1 origin ${OUT_BRANCH:-ci/emu-out3} && git reset -q --hard FETCH_HEAD
mkdir -p design_20270102/8833c9700/phone
[ -d /tmp/mr/res/design_20270102/8833c9700/phone ] && cp -r /tmp/mr/res/design_20270102/8833c9700/phone/. design_20270102/8833c9700/phone/
cp /tmp/mr/res/out_meta_row.txt design_20270102/8833c9700/phone/ 2>/dev/null
grep -h "^SUMMARY" design_20270102/8833c9700/phone/*.txt | tail -3
cp /tmp/rec.txt design_20270102/8833c9700/phone/recover_meta_row.txt
git add design_20270102/8833c9700 && git commit -qm "out matrix meta meta_row 8833c9700" && for i in 1 2 3 4 5; do git pull -q --rebase -X theirs origin ${OUT_BRANCH:-ci/emu-out3} && git push -q origin HEAD:${OUT_BRANCH:-ci/emu-out3} && break; sleep $((i*7)); done
git log --oneline -1
mkdir -p /tmp/w/out/res; cp /tmp/rec.txt /tmp/w/out/res/rec.txt
