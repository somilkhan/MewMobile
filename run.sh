#!/bin/bash
# Remote command loop: polls origin/ci/emu-cmd for cmd.sh, runs it, pushes output to origin/${OUT_BRANCH}.
set -x
adb wait-for-device
adb root || true; sleep 3; adb wait-for-device
git config --global user.name emu-bot; git config --global user.email emu-bot@users.noreply.github.com
REPO="https://x-access-token:${GH_TOKEN}@github.com/${GITHUB_REPOSITORY}.git"
mkdir -p /tmp/w && cd /tmp/w
if git ls-remote --exit-code "$REPO" refs/heads/${OUT_BRANCH} >/dev/null; then
  git clone -q --depth 1 -b ${OUT_BRANCH} "$REPO" out && cd out
else
  git init -q out && cd out && git remote add origin "$REPO"
  git checkout -q --orphan ${OUT_BRANCH}
fi
cd /tmp/w
last=""
end=$((SECONDS+19800))
set +x
# The CI emulator can die under load; relaunch the same AVD instead of losing the run.
ensure_emulator(){
  adb get-state >/dev/null 2>&1 && return 0
  pgrep -f qemu-system >/dev/null && { timeout 120 adb wait-for-device; return 0; }
  echo "emulator gone, relaunching $(date)" >> /tmp/emu-restarts.log
  # Optional overrides from the command branch: gpu (e.g. guest), mem (MB).
  G=$(cat /tmp/w/cmd/gpu 2>/dev/null || echo swiftshader_indirect); M=$(cat /tmp/w/cmd/mem 2>/dev/null || echo 4096)
  nohup $ANDROID_HOME/emulator/emulator -avd test -no-window -gpu $G -noaudio -no-boot-anim -no-snapshot -memory $M -cores 4 > /tmp/emulator.log 2>&1 &
  timeout 300 adb wait-for-device
  until [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = "1" ]; do sleep 3; done
  adb root || true; sleep 3; adb wait-for-device
}
# Matrix mode: one job per device runs cmd/auto.sh (every chunk on matrix.env's APK) without polling.
if [ -n "$MATRIX_DEV" ]; then
  sha=$(git ls-remote "$REPO" refs/heads/${CMD_BRANCH} | cut -f1); last=$sha
  rm -rf cmd && git clone -q --depth 1 -b ${CMD_BRANCH} "$REPO" cmd
  ensure_emulator
  [ -f cmd/auto.sh ] && MATRIX_DEV=$MATRIX_DEV OUT_BRANCH=$OUT_BRANCH bash cmd/auto.sh
  # only the phone job stays on for ad-hoc commands afterwards
  [ "$MATRIX_DEV" = phone ] || exit 0
fi
while [ $SECONDS -lt $end ]; do
  sha=$(git ls-remote "$REPO" refs/heads/${CMD_BRANCH} | cut -f1)
  if [ -n "$sha" ] && [ "$sha" != "$last" ]; then
    last=$sha
    rm -rf cmd && git clone -q --depth 1 -b ${CMD_BRANCH} "$REPO" cmd
    [ -f cmd/stop ] && break
    ensure_emulator
    rm -rf /tmp/w/out/res; mkdir -p /tmp/w/out/res
    ( cd /tmp/w/out/res && timeout 900 bash /tmp/w/cmd/cmd.sh > out.txt 2>&1; echo "EXIT=$?" >> out.txt )
    cd /tmp/w/out && echo "$sha" > res/cmd_sha && git add -A && git commit -qm "out $sha" && git push -q origin ${OUT_BRANCH}; cd /tmp/w
  fi
  sleep 5
done
# restart 2026-12-31T02:47:42Z
# restart 2026-12-31T07:32:39Z
# restart 2026-12-31T08:24:51Z
# restart 2026-12-31T21:51:08Z
# restart 2027-01-01T00:23:48Z
# restart 2027-01-01T10:50:00Z
# restart 2027-01-01T16:17:37Z
# restart 2027-01-01T19:55:00Z matrix phone/small/tablet
# restart 2027-01-01T20:47:27Z
# meta_play3 2027-01-01T22:23:43Z
# final matrix 75e79eaa4 2027-01-01T22:38:51Z
# cycle-3 retest r3 on release/1.3.0 fa9e6ffff, APK 53238465521, harness ci/emu-cmd3 560b01d 2027-01-02T05:54:55Z
# r3b small-only r_cards2 2027-01-02T06:10:52Z
# r3b phone+tablet r_play2 2027-01-02T06:23:30Z
# r3c phone r_play3 + meta prio2/swap2 2027-01-02T07:00:11Z
