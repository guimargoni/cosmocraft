#!/bin/bash
# usage: hub-terrain-seeds.sh <dir> <tag> seeds...
# Measures the Sanctuary hub land (scenario hubterrain) on several seeds, in a throwaway game directory.
# Example: bash tools/hub-terrain-seeds.sh run/validacao-q13 depois 12345 1 42 777 8675309
dir=$1; tag=$2; shift 2
for s in "$@"; do
  mkdir -p tools/out; AUTOTEST_DIR=$dir AUTOTEST_ONLY=hubterrain AUTOTEST_SEED=$s AUTOTEST_SIZE=1280x720 ./gradlew runClientAutotest --offline --no-configuration-cache -I tools/isolated-run.init.gradle > tools/out/q13-$tag-$s.log 2>&1
  echo "seed $s exit $?"; grep -E "TERRAIN|CHECK|RESULT|Campaign home|Prologue places" tools/out/q13-$tag-$s.log
done
