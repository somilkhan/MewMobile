#!/bin/bash
# Matrix mode (ci/remote-emulator matrix job, one emulator per device): run every chunk for $MATRIX_DEV on the
# APK/commit in matrix.env, push each chunk's output to ci/emu-out3 as soon as it finishes.
source /tmp/w/cmd/matrix.env   # COMMIT, RUN, CHUNKS, optional SWIFT_CHUNK
DEV=$MATRIX_DEV; RES=/tmp/w/out/res_$DEV; mkdir -p $RES
push(){ cd /tmp/w/out; git add -A res_$DEV design_20270102 >/dev/null 2>&1; git commit -qm "out matrix $DEV $1 $COMMIT" || { cd /tmp/w; return 0; }
  for i in 1 2 3 4 5; do git pull -q --rebase -X theirs origin ${OUT_BRANCH} && git push -q origin HEAD:${OUT_BRANCH} && break; sleep $((i*7)); done; cd /tmp/w; }
one(){ local ch=$1 extra=$2; echo "$(date -u +%T) start $ch $extra" >> $RES/progress.txt
  ( cd $RES && timeout 2400 env $extra bash -c "COMMIT=$COMMIT RUN=$RUN DEV=$DEV CH=$ch; source /tmp/w/cmd/plib.sh; source /tmp/w/cmd/pass/$ch.sh; finish" > out_${ch}${extra:+_alt}.txt 2>&1; echo "EXIT=$?" >> out_${ch}${extra:+_alt}.txt )
  grep -h "^SUMMARY" $RES/out_${ch}${extra:+_alt}.txt | tail -1 >> $RES/progress.txt; push $ch; }
# optional: one chunk on the default swiftshader_indirect GPU first (before plib relaunches on guest)
[ "$DEV" = phone ] && [ -n "$SWIFT_CHUNK" ] && one $SWIFT_CHUNK "KEEPGPU=swiftshader_indirect DEVDIR=phone_swiftshader"
for ch in $CHUNKS; do one $ch; done
echo "$(date -u +%T) MATRIX-DONE $DEV" >> $RES/progress.txt; push done
