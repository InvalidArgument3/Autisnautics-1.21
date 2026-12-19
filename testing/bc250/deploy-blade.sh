#!/usr/bin/env bash
# Run from a dev machine (Git Bash / Linux) to install or refresh the Autisnautics
# test harness on ONE BC-250 blade. Needs the blade lease: claim it first.
#   ./deploy-blade.sh bc2                 # scripts + setup only (fast, safe to repeat)
#   ./deploy-blade.sh bc2 --full [REF]    # + build/deploy REF (default main) + prime + smoke
set -euo pipefail
BLADE="${1:?usage: deploy-blade.sh bcN [--full [REF]]}"; shift || true
FULL=0; REF=main
if [ "${1:-}" = "--full" ]; then FULL=1; REF="${2:-main}"; fi
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
DEST=/home/tester/autis/bin

ssh "$BLADE" "mkdir -p $DEST"
# tar over ssh: no rsync/scp quirks, keeps the exec bit, strips CRs from a CRLF checkout
( cd "$HERE" && tar cf - autis autis-* lfs-fetch.py lib.sh smoke-ignore.txt ) | ssh "$BLADE" "tar xf - -C $DEST && sed -i 's/\r\$//' $DEST/* && chown -R tester:tester /home/tester/autis && chmod +x $DEST/autis*"
ssh "$BLADE" "$DEST/autis setup $BLADE"
if [ "$FULL" = 1 ]; then
  ssh "$BLADE" "$DEST/autis update $REF"
  ssh "$BLADE" "$DEST/autis prime"
  ssh "$BLADE" "$DEST/autis server-smoke"
  ssh "$BLADE" "$DEST/autis world-check"
  # client smoke: title screen -> screenshot copied back here. LOOK at it before trusting it.
  ssh "$BLADE" "$DEST/autis client-start --wait 600 && $DEST/autis dismiss 4 && $DEST/autis shot /home/tester/autis/out/title-$BLADE.png; $DEST/autis client-stop"
  scp -q "$BLADE:/home/tester/autis/out/title-$BLADE.png" "${TMPDIR:-/tmp}/title-$BLADE.png" && echo "title screenshot: ${TMPDIR:-/tmp}/title-$BLADE.png"
fi
ssh "$BLADE" "$DEST/autis status"
