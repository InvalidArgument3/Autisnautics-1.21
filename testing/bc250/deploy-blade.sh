#!/usr/bin/env bash
# Run from a dev machine (Git Bash / Linux) to install or refresh the Autisnautics
# portablemc test harness on ONE BC-250 blade. Needs the blade lease: claim it first.
#   ./deploy-blade.sh bc1                 # scripts + setup only (fast, safe to repeat)
#   ./deploy-blade.sh bc1 --full [REF]    # + build/deploy REF (default main) + prime + smoke
set -euo pipefail
BLADE="${1:?usage: deploy-blade.sh bcN [--full [REF]]}"; shift || true
FULL=0; REF=main
if [ "${1:-}" = "--full" ]; then FULL=1; REF="${2:-main}"; fi
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
AUTIS_HOME="${AUTIS_HOME:-/home/tester/autis}"
DEST="$AUTIS_HOME/bin"

ssh "$BLADE" "mkdir -p $DEST"
# tar over ssh: no rsync/scp quirks, keeps the exec bit, strips CRs from a CRLF checkout
( cd "$HERE" && tar cf - autis autis-* lfs-fetch.py lib.sh smoke-ignore.txt ) | \
  ssh "$BLADE" "tar xf - -C $DEST && rm -f $DEST/autis-netproxy.py && sed -i 's/\r\$//' $DEST/* && chown -R tester:tester $AUTIS_HOME && chmod +x $DEST/autis* $DEST/lfs-fetch.py"
ssh "$BLADE" "AUTIS_HOME=$AUTIS_HOME $DEST/autis setup $BLADE"
if [ "$FULL" = 1 ]; then
  ssh "$BLADE" "AUTIS_HOME=$AUTIS_HOME $DEST/autis update $REF"
  ssh "$BLADE" "AUTIS_HOME=$AUTIS_HOME $DEST/autis prime"
  ssh "$BLADE" "AUTIS_HOME=$AUTIS_HOME $DEST/autis server-smoke"
  ssh "$BLADE" "AUTIS_HOME=$AUTIS_HOME $DEST/autis world-check"
  # client smoke: title screen -> screenshot copied back here. LOOK at it before trusting it.
  ssh "$BLADE" "AUTIS_HOME=$AUTIS_HOME $DEST/autis client-start --wait 600 && AUTIS_HOME=$AUTIS_HOME $DEST/autis dismiss 4 && AUTIS_HOME=$AUTIS_HOME $DEST/autis shot $AUTIS_HOME/out/title-$BLADE.png; AUTIS_HOME=$AUTIS_HOME $DEST/autis client-stop"
  scp -q "$BLADE:$AUTIS_HOME/out/title-$BLADE.png" "${TMPDIR:-/tmp}/title-$BLADE.png" && echo "title screenshot: ${TMPDIR:-/tmp}/title-$BLADE.png"
fi
ssh "$BLADE" "AUTIS_HOME=$AUTIS_HOME $DEST/autis status"
