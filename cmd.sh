# recover meta_row (8833c9700) output: the previous cmd ran with cwd /tmp/w/out/res, so plib wrote to
# res/design_20270102/... and the path-scoped git add matched nothing; the loop's unrebased push was rejected.
# The loop's local commit still holds the files.
cd /tmp/w/out; git log --oneline -3; mkdir -p /tmp/mr
git archive HEAD res/design_20270102/8833c9700 | tar -x -C /tmp/mr && echo "recovered $(find /tmp/mr -type f | wc -l) files"
ls /tmp/mr/res/design_20270102/8833c9700/phone | head -50
git fetch -q --depth 1 origin ${OUT_BRANCH:-ci/emu-out3} && git reset -q --hard FETCH_HEAD
mkdir -p design_20270102/8833c9700 && cp -r /tmp/mr/res/design_20270102/8833c9700/phone design_20270102/8833c9700/
grep -h "^SUMMARY" design_20270102/8833c9700/phone/*.txt | tail -3
git add design_20270102/8833c9700 && git commit -qm "out matrix meta meta_row 8833c9700" && for i in 1 2 3 4 5; do git pull -q --rebase -X theirs origin ${OUT_BRANCH:-ci/emu-out3} && git push -q origin HEAD:${OUT_BRANCH:-ci/emu-out3} && break; sleep $((i*7)); done
git log --oneline -1
