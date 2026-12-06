#!/usr/bin/env bash
# Contact sheet of a showcase clip: one frame every STEP seconds (default 0.4), 4 columns, 480 px wide each.
# Usage: tools/showcase-sheet.sh <clip.mp4> <out.jpg> [step] [start]
FF="${FFMPEG:-ffmpeg}"
step="${3:-0.4}"; start="${4:-0.8}"
"$FF" -loglevel error -y -ss "$start" -i "$1" -vf "fps=1/$step,scale=480:-1,tile=4x4:padding=4" -frames:v 1 -q:v 3 "$2"
