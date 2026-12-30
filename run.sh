#!/bin/bash
# Remote command loop: polls origin/ci/emu-cmd for cmd.sh, runs it, pushes output to origin/${OUT_BRANCH}.
set -x
adb wait-for-device
adb root || true; sleep 3; adb wait-for-device
git config --global user.name emu-bot; git config --global user.email emu-bot@users.noreply.github.com
REPO="https://x-access-token:${GH_TOKEN}@github.com/${GITHUB_REPOSITORY}.git"
mkdir -p /tmp/w && cd /tmp/w
git init -q out && cd out && git remote add origin "$REPO"
git checkout -q --orphan ${OUT_BRANCH}
cd /tmp/w
last=""
end=$((SECONDS+19800))
set +x
while [ $SECONDS -lt $end ]; do
  sha=$(git ls-remote "$REPO" refs/heads/${CMD_BRANCH} | cut -f1)
  if [ -n "$sha" ] && [ "$sha" != "$last" ]; then
    last=$sha
    rm -rf cmd && git clone -q --depth 1 -b ${CMD_BRANCH} "$REPO" cmd
    [ -f cmd/stop ] && break
    rm -rf /tmp/w/out/res; mkdir -p /tmp/w/out/res
    ( cd /tmp/w/out/res && timeout 1500 bash /tmp/w/cmd/cmd.sh > out.txt 2>&1; echo "EXIT=$?" >> out.txt )
    cd /tmp/w/out && echo "$sha" > res/cmd_sha && git add -A && git commit -qm "out $sha" && git push -q origin ${OUT_BRANCH}; cd /tmp/w
  fi
  sleep 5
done
