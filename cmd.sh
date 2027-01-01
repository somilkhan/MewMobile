# cs_metadata_engineer: one meta-only phone chunk on the phone loop, after this job's matrix chunks
( timeout 840 bash -c "COMMIT=8833c9700 RUN=53210682038 DEV=phone CH=meta_row; source /tmp/w/cmd/plib.sh; source /tmp/w/cmd/pass/meta_row.sh; finish" > out_meta_row.txt 2>&1; echo "EXIT=$?" >> out_meta_row.txt )
grep -h "^SUMMARY" out_meta_row.txt | tail -1
# push here with pull --rebase (the loop's own push has no rebase and other matrix jobs push to the same branch)
cp out_meta_row.txt /tmp/w/out/design_20270102/8833c9700/phone/ 2>/dev/null
cd /tmp/w/out && git add design_20270102/8833c9700 && git commit -qm "out matrix meta meta_row 8833c9700" && for i in 1 2 3 4 5; do git pull -q --rebase -X theirs origin ${OUT_BRANCH:-ci/emu-out3} && git push -q origin HEAD:${OUT_BRANCH:-ci/emu-out3} && break; sleep $((i*7)); done
