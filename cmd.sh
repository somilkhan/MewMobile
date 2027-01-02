# recover meta_row (8833c9700) output, attempt 3: the files sit at design_20270102/8833c9700/phone in loop commit edb5f0b
exec > /tmp/rec3.txt 2>&1
cd /tmp/w/out; rm -rf /tmp/mr3; mkdir -p /tmp/mr3
git archive edb5f0b6282bcd4092ccc513002c0a671631844f design_20270102/8833c9700 | tar -x -C /tmp/mr3 && ls -la /tmp/mr3/design_20270102/8833c9700/phone
git fetch -q --depth 1 origin ${OUT_BRANCH:-ci/emu-out3} && git reset -q --hard FETCH_HEAD
mkdir -p design_20270102/8833c9700/phone && cp -n /tmp/mr3/design_20270102/8833c9700/phone/* design_20270102/8833c9700/phone/
cp /tmp/rec3.txt design_20270102/8833c9700/phone/recover3_meta_row.txt
git add design_20270102/8833c9700 && git commit -qm "out matrix meta meta_row 8833c9700 (screenshots and logs)" && for i in 1 2 3 4 5; do git pull -q --rebase -X theirs origin ${OUT_BRANCH:-ci/emu-out3} && git push -q origin HEAD:${OUT_BRANCH:-ci/emu-out3} && break; sleep $((i*7)); done
mkdir -p /tmp/w/out/res; cp /tmp/rec3.txt /tmp/w/out/res/rec.txt
