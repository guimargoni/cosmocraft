// Lancamento 1 showcase: joins the game audio (OpenAL Soft wave writer) to the recorded clips.
// Each line of <CAPTURE_DIR>/capture_log.csv names a clip and the byte range of the session WAV written while it was
// recorded. The audio of that range is cut and muxed into the clip (video copied as is). Already muxed clips are listed
// in audio/muxed.txt and skipped, so the script can run after every session.
// Usage: node tools/showcase-mux.mjs <CAPTURE_DIR> [ffmpeg]
import fs from 'node:fs';
import path from 'node:path';
import { execFileSync } from 'node:child_process';

const dir = path.resolve(process.argv[2] || 'artifacts/showcase');
const ffmpeg = process.argv[3] || process.env.FFMPEG || 'ffmpeg';
const logFile = path.join(dir, 'capture_log.csv');
const doneFile = path.join(dir, 'audio', 'muxed.txt');
if (!fs.existsSync(logFile)) {
  console.error('no capture log at', logFile);
  process.exit(1);
}
const done = new Set(fs.existsSync(doneFile) ? fs.readFileSync(doneFile, 'utf8').split(/\r?\n/).filter(Boolean) : []);

function wavInfo(file) {
  const fd = fs.openSync(file, 'r');
  const head = Buffer.alloc(4096);
  const n = fs.readSync(fd, head, 0, head.length, 0);
  fs.closeSync(fd);
  let p = 12, byteRate = 0, dataOffset = -1;
  while (p + 8 <= n) {
    const id = head.toString('ascii', p, p + 4);
    const size = head.readUInt32LE(p + 4);
    if (id === 'fmt ') byteRate = head.readUInt32LE(p + 16);
    if (id === 'data') { dataOffset = p + 8; break; }
    p += 8 + size + (size % 2);
  }
  return { byteRate, dataOffset };
}

const lines = fs.readFileSync(logFile, 'utf8').split(/\r?\n/).filter(Boolean).slice(1);
const latest = new Map(); // a clip recorded again keeps only its last take
for (const line of lines) {
  const f = line.split(',');
  latest.set(f[0], { clip: f[0], audio: f[7], start: Number(f[8]), end: Number(f[9]) });
}
let muxed = 0, skipped = 0, missing = 0;
for (const r of latest.values()) {
  const key = r.clip + '|' + r.audio + '|' + r.start;
  const video = path.join(dir, r.clip);
  if (done.has(key)) { skipped++; continue; }
  if (!r.audio || r.start < 0 || !fs.existsSync(r.audio) || !fs.existsSync(video)) { missing++; continue; }
  const { byteRate, dataOffset } = wavInfo(r.audio);
  if (!byteRate || dataOffset < 0) { console.error('bad wav header', r.audio); missing++; continue; }
  const ss = Math.max(0, (r.start - dataOffset) / byteRate);
  const tt = Math.max(0.05, (r.end - r.start) / byteRate);
  const tmp = video.replace(/\.mp4$/, '.mux.mp4');
  execFileSync(ffmpeg, ['-loglevel', 'error', '-y', '-i', video, '-ignore_length', '1', '-ss', ss.toFixed(3), '-t', tt.toFixed(3), '-i', r.audio,
    '-map', '0:v:0', '-map', '1:a:0', '-c:v', 'copy', '-af', 'apad', '-shortest', '-c:a', 'aac', '-b:a', '192k', '-movflags', '+faststart', tmp]);
  fs.renameSync(tmp, video);
  fs.appendFileSync(doneFile, key + '\n');
  muxed++;
}
console.log(`muxed ${muxed}, already ${skipped}, without audio ${missing}`);
