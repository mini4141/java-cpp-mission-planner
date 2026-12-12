#!/usr/bin/env bash
# Run scripts/capture.js in the official Playwright image on the compose network (nothing installed on the PC).
#   playwright.sh app <base-url> <out-dir> <name-infix> <junit-dir>
#   playwright.sh page <url> <out-file>
source "$(dirname "${BASH_SOURCE[0]}")/lib.sh"
mode="$1"; shift
mounts=(-v "$(winpath "$ROOT/scripts"):/work:ro")
if [ "$mode" = app ]; then
  mkdir -p "$2" "$4"; mounts+=(-v "$(winpath "$2"):/out/shots" -v "$(winpath "$4"):/out/junit"); set -- "$1" /out/shots "$3" /out/junit
else
  mkdir -p "$(dirname "$2")"; mounts+=(-v "$(winpath "$(dirname "$2")"):/out/shots"); set -- "$1" "/out/shots/$(basename "$2")"
fi
docker run --rm --network "${PW_NETWORK:-jcmp_default}" "${mounts[@]}" mcr.microsoft.com/playwright:v1.49.1-noble \
  sh -c 'mkdir -p /tmp/pw && cd /tmp/pw && npm init -y >/dev/null && npm i --silent playwright@1.49.1 && NODE_PATH=/tmp/pw/node_modules node /work/capture.js "$0" "$@"' "$mode" "$@"
