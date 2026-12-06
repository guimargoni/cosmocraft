#!/usr/bin/env bash
# Lancamento 1: records the technique showcase (two views per technique) in a throwaway game directory and muxes the
# game audio. Usage: tools/showcase-run.sh <armors|all> [slots] [set]   e.g. tools/showcase-run.sh pegasus 0,1,2,3,4 raw
# Needs FFmpeg (FFMPEG=path or on PATH). Output: artifacts/showcase/<set>/<armor>/<armor>_tNN_{1p,side}.mp4
set -u
cd "$(dirname "$0")/.."
export AUTOTEST_ONLY=showcase AUTOTEST_ARMOR="${1:-pegasus}" AUTOTEST_SLOTS="${2:-0,1,2,3,4}" SHOWCASE_SET="${3:-raw}"
export AUTOTEST_DIR="run/showcase-l1" AUTOTEST_SIZE=1920x1080 AUTOTEST_SEED=424242
export CAPTURE_DIR="$(pwd -W 2>/dev/null || pwd)/artifacts/showcase"
export FFMPEG="${FFMPEG:-ffmpeg}"
mkdir -p artifacts/showcase/audio
export CAPTURE_AUDIO_FILE="$CAPTURE_DIR/audio/session_$(date +%Y%m%d_%H%M%S).wav"
export ALSOFT_CONF="$CAPTURE_DIR/audio/alsoft.ini"
printf "[general]
channels=stereo
frequency=48000
[wave]
file=%s
" "$CAPTURE_AUDIO_FILE" > artifacts/showcase/audio/alsoft.ini
rm -rf "$AUTOTEST_DIR"
mkdir -p artifacts/showcase
./gradlew.bat runClientAutotest -I tools/isolated-run.init.gradle --offline > "artifacts/showcase/run_${SHOWCASE_SET}.log" 2>&1
status=$?
node tools/showcase-mux.mjs artifacts/showcase "$FFMPEG"
grep -h "\[Showcase\]\|\[Capture\] STOP\|CHECK FAIL\|STEP FAIL" "$AUTOTEST_DIR/logs/latest.log" | tail -40
echo "gradle exit $status"
exit $status
