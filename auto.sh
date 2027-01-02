#!/bin/bash
# Matrix mode (ci/remote-emulator matrix job, one emulator per device): run every chunk for $MATRIX_DEV on the
# APK/commit in matrix.env, push each chunk's output to ci/emu-out3 as soon as it finishes.
source /tmp/w/cmd/matrix.env   # COMMIT, RUN, CHUNKS, optional SWIFT_CHUNK
DEV=$MATRIX_DEV; RES=/tmp/w/out/res_$MATRIX_DEV; mkdir -p $RES
# "meta" job: cs_metadata_engineer's three phone chunks on their own APK (feature/cs3-addon-metadata), on a 4th emulator
# "phone2" job: a second phone emulator takes PHONE2_CHUNKS (1080x2400 chunks run ~2x slower than small/tablet)
if [ "$MATRIX_DEV" = phone ] && [ -n "$PHONE_CHUNKS" ]; then CHUNKS=$PHONE_CHUNKS; fi
if [ "$MATRIX_DEV" = phone2 ]; then DEV=phone; CHUNKS=$PHONE2_CHUNKS; SWIFT_CHUNK=; fi
# r3 retest (/root): per-device chunk lists and a separate output dir (<dev>_r3) so the run-53238513791 evidence stays
if [ "$MATRIX_DEV" = small ] && [ -n "$SMALL_CHUNKS" ]; then CHUNKS=$SMALL_CHUNKS; fi
if [ "$MATRIX_DEV" = tablet ] && [ -n "$TABLET_CHUNKS" ]; then CHUNKS=$TABLET_CHUNKS; fi
if [ "$MATRIX_DEV" = meta ]; then DEV=phone; COMMIT=$META_COMMIT; RUN=$META_RUN; CHUNKS=$META_CHUNKS; SWIFT_CHUNK=; fi
[ -n "$DEVSUFFIX" ] && export DEVDIR=${DEV}${DEVSUFFIX}
# wait for the APK build to finish before the first install
for i in $(seq 1 60); do c=$(gh api repos/$GITHUB_REPOSITORY/actions/runs/$RUN -q '.status+"/"+(.conclusion//"")'); echo "$(date -u +%T) apk $RUN $c" >> $RES/progress.txt; [ "${c%%/*}" = completed ] && break; sleep 60; done
push(){ cd /tmp/w/out; git add -A res_$MATRIX_DEV design_20270102 >/dev/null 2>&1; git commit -qm "out matrix $MATRIX_DEV $1 $COMMIT" || { cd /tmp/w; return 0; }
  for i in 1 2 3 4 5; do git pull -q --rebase -X theirs origin ${OUT_BRANCH} && git push -q origin HEAD:${OUT_BRANCH} && break; sleep $((i*7)); done; cd /tmp/w; }
one(){ local ch=$1 extra=$2; echo "$(date -u +%T) start $ch $extra" >> $RES/progress.txt
  ( cd $RES && timeout 2400 env $extra bash -c "COMMIT=$COMMIT RUN=$RUN DEV=$DEV CH=$ch; source /tmp/w/cmd/plib.sh; source /tmp/w/cmd/pass/$ch.sh; finish" > out_${ch}${extra:+_alt}.txt 2>&1; echo "EXIT=$?" >> out_${ch}${extra:+_alt}.txt )
  grep -h "^SUMMARY" $RES/out_${ch}${extra:+_alt}.txt | tail -1 >> $RES/progress.txt; push $ch; }
# optional: one chunk on the default swiftshader_indirect GPU first (before plib relaunches on guest)
[ "$DEV" = phone ] && [ -n "$SWIFT_CHUNK" ] && one $SWIFT_CHUNK "KEEPGPU=swiftshader_indirect DEVDIR=phone_swiftshader"
for ch in $CHUNKS; do one $ch; done
echo "$(date -u +%T) MATRIX-DONE $MATRIX_DEV" >> $RES/progress.txt; push done
