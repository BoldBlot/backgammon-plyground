#!/bin/sh
# Builds and runs pool_prio_check on the host to verify PureTD worker-thread nice inheritance
# for both PTDF_POOL=1 (persistent pool) and PTDF_POOL=0 (per-call threads).
set -eu

DIR=$(cd "$(dirname "$0")" && pwd)
ROOT=$(cd "$DIR/../.." && pwd)
ASSETS="${1:-$ROOT/app/src/main/assets/puretd}"
BUILD="${BUILD_DIR:-$ROOT/build/pool-prio-check}"
BIN="$BUILD/pool_prio_check"
CC="${CC:-cc}"

SIMD=""
if [ -r /proc/cpuinfo ] && grep -qE '^flags[[:space:]]*:.*\bavx2\b' /proc/cpuinfo; then
    SIMD="-mavx2"
fi

mkdir -p "$BUILD"
"$CC" -std=gnu11 -O3 $SIMD -ffp-contract=off -Wall -Wextra -Wno-unused-parameter -Wno-unused-function \
    -I"$DIR" "$DIR/pool_prio_check.c" "$DIR/ptd.c" "$DIR/bg_engine.c" \
    -o "$BIN" -lpthread -lm

printf "%-11s | %-8s | %-6s | %-11s | %-6s | %-11s | %-6s | %s\n" \
    "mode" "order" "A nice" "A workers" "B nice" "B workers" "reused" "result"
printf "%-11s-+-%-8s-+-%-6s-+-%-11s-+-%-6s-+-%-11s-+-%-6s-+-%s\n" \
    "-----------" "--------" "------" "-----------" "------" "-----------" "------" "--------"

rc=0
PTDF_POOL=1 "$BIN" "$ASSETS" 10 0 4 || rc=1
PTDF_POOL=1 "$BIN" "$ASSETS" 0 10 4 || rc=1
PTDF_POOL=0 "$BIN" "$ASSETS" 10 0 4 || rc=1
PTDF_POOL=0 "$BIN" "$ASSETS" 0 10 4 || rc=1
exit "$rc"
