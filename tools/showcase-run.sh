#!/usr/bin/env bash
# Lancamento 1: records the technique showcase (two views per technique) in a throwaway game directory and muxes the
# game audio. Usage: tools/showcase-run.sh <armors|all> [slots] [set]   e.g. tools/showcase-run.sh pegasus 0,1,2,3,4 raw
# Needs FFmpeg (FFMPEG=path or on PATH). Output: $SHOWCASE_OUT (default artifacts/showcase)/<set>/<armor>/<armor>_tNN_{1p,side}.mp4
set -u
cd "$(dirname "$0")/.."
OUT="${SHOWCASE_OUT:-artifacts/showcase}"
mkdir -p "$OUT/audio"
OUT_ABS="$(cd "$OUT" && (pwd -W 2>/dev/null || pwd))"
export AUTOTEST_ONLY=showcase AUTOTEST_ARMOR="${1:-pegasus}" AUTOTEST_SLOTS="${2:-0,1,2,3,4}" SHOWCASE_SET="${3:-raw}"
export AUTOTEST_DIR="run/showcase-l1" AUTOTEST_SIZE=1920x1080 AUTOTEST_SEED=424242
export CAPTURE_DIR="$OUT_ABS"
export FFMPEG="${FFMPEG:-ffmpeg}"
export CAPTURE_AUDIO_FILE="$OUT_ABS/audio/session_$(date +%Y%m%d_%H%M%S).wav"
export ALSOFT_CONF="$OUT_ABS/audio/alsoft_$SHOWCASE_SET.ini"
printf "[general]\nchannels=stereo\nfrequency=48000\n[wave]\nfile=%s\n" "$CAPTURE_AUDIO_FILE" > "$ALSOFT_CONF"
rm -rf "$AUTOTEST_DIR"
./gradlew.bat runClientAutotest -I tools/isolated-run.init.gradle --offline > "$OUT/run_${SHOWCASE_SET}.log" 2>&1
status=$?
node tools/showcase-mux.mjs "$OUT" "$FFMPEG"
grep -h "\[Capture\] STOP\|CHECK FAIL\|STEP FAIL" "$AUTOTEST_DIR/logs/latest.log" | tail -40
echo "gradle exit $status"
exit $status
