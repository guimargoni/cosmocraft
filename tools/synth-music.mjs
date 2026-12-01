// Procedural music for Cosmocraft: three original tracks composed and synthesized here (no samples, no
// borrowed melodies), written as WAV and converted to OGG with ffmpeg.
//   rodorio    - the village by day: plucked lyre, a flute melody, a soft frame drum (D minor, 84 BPM)
//   battle     - boss fights: drums, string ostinato, brass and choir (D minor/Phrygian, 138 BPM)
//   sanctuary  - the Sanctuary and the 12 Houses: solemn choir and bells (66 BPM)
// Usage (project root):  node tools/synth-music.mjs [name]
import { writeFileSync, mkdirSync } from "node:fs";
import { execFileSync } from "node:child_process";
import path from "node:path";

const SR = 44100;
const OUT = "src/main/resources/assets/cosmocraft/sounds/music";
const TMP = "tools/out/wav";
mkdirSync(OUT, { recursive: true });
mkdirSync(TMP, { recursive: true });

let seed = 777;
const rand = () => ((seed = (seed * 1664525 + 1013904223) >>> 0) / 4294967296);
const noise = () => rand() * 2 - 1;
const TAU = Math.PI * 2;
const buf = (sec) => new Float32Array(Math.round(sec * SR));
const midi = (m) => 440 * Math.pow(2, (m - 69) / 12);
const NOTE = { C: 0, "C#": 1, Db: 1, D: 2, "D#": 3, Eb: 3, E: 4, F: 5, "F#": 6, Gb: 6, G: 7, "G#": 8, Ab: 8, A: 9, "A#": 10, Bb: 10, B: 11 };
/** "A4" -> MIDI number. */
const n = (s) => {
  const m = s.match(/^([A-G][#b]?)(-?\d)$/);
  return 12 * (parseInt(m[2]) + 1) + NOTE[m[1]];
};

function mixInto(dst, src, atSec, gain = 1) {
  const o = Math.round(atSec * SR);
  for (let i = 0; i < src.length; i++) {
    const j = i + o;
    if (j >= 0 && j < dst.length) dst[j] += src[i] * gain;
  }
}

function lowpass(src, cutoff) {
  const out = new Float32Array(src.length);
  let y = 0;
  const a = 1 - Math.exp(-TAU * cutoff / SR);
  for (let i = 0; i < src.length; i++) {
    y += a * (src[i] - y);
    out[i] = y;
  }
  return out;
}

function bandpass(src, f, q = 3) {
  const out = new Float32Array(src.length);
  let low = 0, band = 0;
  const fc = 2 * Math.sin(Math.PI * Math.min(f, SR / 6) / SR);
  for (let i = 0; i < src.length; i++) {
    const high = src[i] - low - band / q;
    band += fc * high;
    low += fc * band;
    out[i] = band;
  }
  return out;
}

function reverb(src, amount = 0.3, room = 0.84) {
  const wet = new Float32Array(src.length);
  for (const d of [1557, 1617, 1491, 1422, 1277, 1356]) {
    const line = new Float32Array(d);
    let idx = 0;
    for (let i = 0; i < src.length; i++) {
      const y = line[idx];
      line[idx] = src[i] + y * room;
      wet[i] += y / 6;
      idx = (idx + 1) % d;
    }
  }
  for (const d of [225, 556, 441]) {
    const line = new Float32Array(d);
    let idx = 0;
    for (let i = 0; i < src.length; i++) {
      const b = line[idx];
      const y = -wet[i] + b;
      line[idx] = wet[i] + b * 0.5;
      wet[i] = y;
      idx = (idx + 1) % d;
    }
  }
  return src.map((v, i) => v * (1 - amount) + wet[i] * amount);
}

// ---------------------------------------------------------------- instruments

/** Plucked string (Karplus-Strong): the lyre. */
function pluck(freq, sec, damp = 0.996, bright = 0.5) {
  const out = buf(sec);
  const period = Math.max(2, Math.round(SR / freq));
  const line = new Float32Array(period);
  for (let i = 0; i < period; i++) line[i] = noise();
  let idx = 0, prev = 0;
  for (let i = 0; i < out.length; i++) {
    const cur = line[idx];
    const next = line[(idx + 1) % period];
    const v = damp * ((1 - bright) * (cur + next) / 2 + bright * cur * 0.5 + bright * prev * 0.5);
    prev = cur;
    line[idx] = v;
    out[i] = cur;
    idx = (idx + 1) % period;
  }
  return lowpass(out, 5000);
}

/** Flute: a sine with a little second harmonic, a late vibrato and breath. */
function flute(freq, sec) {
  const out = buf(sec);
  let ph = 0;
  const breath = bandpass(Float32Array.from({ length: out.length }, noise), freq * 2, 6);
  for (let i = 0; i < out.length; i++) {
    const t = i / SR;
    const vib = t > 0.18 ? 1 + 0.005 * Math.sin(TAU * 5.2 * t) : 1;
    ph += freq * vib / SR;
    const env = Math.min(1, t / 0.07) * Math.min(1, (sec - t) / 0.12);
    out[i] = env * (Math.sin(TAU * ph) + 0.18 * Math.sin(TAU * 2 * ph) + 0.05 * breath[i]);
  }
  return out;
}

/** Saw voice through a low-pass: strings, brass and pads. */
function saw(freq, sec, cutoff, attack = 0.01, release = 0.1, detune = [0]) {
  const out = buf(sec);
  for (const d of detune) {
    let ph = rand();
    const f = freq * (1 + d);
    for (let i = 0; i < out.length; i++) {
      ph += f / SR;
      out[i] += (2 * (ph - Math.floor(ph)) - 1) / detune.length;
    }
  }
  const filtered = lowpass(lowpass(out, cutoff), cutoff * 1.3);
  for (let i = 0; i < filtered.length; i++) {
    const t = i / SR;
    filtered[i] *= Math.min(1, t / attack) * Math.min(1, Math.max(0, (sec - t) / release));
  }
  return filtered;
}

/** Choir: detuned saws shaped by two vowel formants ("ah"). */
function choir(freqs, sec, attack = 0.6) {
  const out = buf(sec);
  for (const f of freqs) mixInto(out, saw(f, sec, 2400, attack, 0.8, [-0.008, -0.003, 0.004, 0.009]), 0, 1);
  const a = bandpass(out, 750, 4), b = bandpass(out, 1150, 5), low = lowpass(out, 500);
  return a.map((v, i) => v * 1.4 + b[i] * 0.9 + low[i] * 0.6);
}

/** FM bell. */
function bell(freq, sec, decay = 1.2) {
  const out = buf(sec);
  for (let i = 0; i < out.length; i++) {
    const t = i / SR;
    const env = Math.pow(0.5, t / decay);
    out[i] = env * Math.sin(TAU * freq * t + 2.2 * env * Math.sin(TAU * freq * 3.5 * t));
  }
  return out;
}

/** Big drum: a falling sine with a noise skin. */
function drum(sec = 0.6, f0 = 110, f1 = 48, decay = 0.18) {
  const out = buf(sec);
  let ph = 0;
  for (let i = 0; i < out.length; i++) {
    const t = i / SR;
    ph += (f1 + (f0 - f1) * Math.exp(-t * 14)) / SR;
    out[i] = Math.tanh(2.2 * Math.sin(TAU * ph) * Math.pow(0.5, t / decay)) + noise() * 0.25 * Math.exp(-t * 60);
  }
  return out;
}

/** Short skin hit (frame drum rim / snare-like). */
function tap(sec = 0.15, f = 1800, decay = 0.03) {
  const out = buf(sec);
  for (let i = 0; i < out.length; i++) out[i] = noise() * Math.pow(0.5, (i / SR) / decay);
  return bandpass(out, f, 1.5);
}

function chordNotes(name, octave) {
  // name like "Dm", "C", "Bb", "A", "Gm", "F"
  const m = name.match(/^([A-G][#b]?)(m?)$/);
  const root = 12 * (octave + 1) + NOTE[m[1]];
  return [root, root + (m[2] ? 3 : 4), root + 7];
}

function save(name, data) {
  let peak = 0;
  for (const v of data) peak = Math.max(peak, Math.abs(v));
  const g = peak > 0 ? 0.85 / peak : 1;
  const bytes = Buffer.alloc(44 + data.length * 2);
  bytes.write("RIFF", 0);
  bytes.writeUInt32LE(36 + data.length * 2, 4);
  bytes.write("WAVEfmt ", 8);
  bytes.writeUInt32LE(16, 16);
  bytes.writeUInt16LE(1, 20);
  bytes.writeUInt16LE(1, 22);
  bytes.writeUInt32LE(SR, 24);
  bytes.writeUInt32LE(SR * 2, 28);
  bytes.writeUInt16LE(2, 32);
  bytes.writeUInt16LE(16, 34);
  bytes.write("data", 36);
  bytes.writeUInt32LE(data.length * 2, 40);
  const fade = SR * 1.5;
  for (let i = 0; i < data.length; i++) {
    const edge = Math.min(1, i / 2000, (data.length - i) / fade);
    bytes.writeInt16LE(Math.round(Math.max(-1, Math.min(1, data[i] * g * edge)) * 32767), 44 + i * 2);
  }
  const wav = path.join(TMP, `music_${name}.wav`);
  writeFileSync(wav, bytes);
  execFileSync("ffmpeg", ["-y", "-loglevel", "error", "-i", wav, "-c:a", "libvorbis", "-q:a", "5", path.join(OUT, `${name}.ogg`)]);
  console.log(`music/${name}.ogg  ${(data.length / SR).toFixed(1)}s`);
}

/** Plays a phrase [[note, beats], ...] (note "-" = rest) with an instrument starting at a time. */
function phrase(dst, notes, startSec, beat, play, gain) {
  let t = startSec;
  for (const [note, beats] of notes) {
    if (note !== "-") mixInto(dst, play(midi(n(note)), beats * beat), t, gain);
    t += beats * beat;
  }
}

// ---------------------------------------------------------------- the tracks

const tracks = {
  rodorio() {
    const bpm = 84, beat = 60 / bpm, bar = beat * 4;
    const prog = ["Dm", "C", "Bb", "A"];
    const bars = 24;
    const out = buf(bars * bar + 3);
    const A = [["A4", 1], ["F4", 0.5], ["G4", 0.5], ["A4", 1], ["D5", 1], ["C5", 1.5], ["Bb4", 0.5], ["A4", 1], ["G4", 1],
      ["F4", 1], ["G4", 0.5], ["A4", 0.5], ["Bb4", 1], ["A4", 1], ["G4", 0.5], ["F4", 0.5], ["E4", 1], ["E4", 2]];
    const B = [["D5", 1], ["E5", 0.5], ["F5", 0.5], ["E5", 1], ["D5", 1], ["C5", 1], ["E5", 1], ["D5", 1], ["C5", 1],
      ["Bb4", 1.5], ["C5", 0.5], ["D5", 1], ["F5", 1], ["E5", 1], ["C#5", 1], ["A4", 2]];
    for (let b = 0; b < bars; b++) {
      const t0 = b * bar;
      const chord = prog[b % 4];
      const [r, third, fifth] = chordNotes(chord, 3);
      const tones = chord === "A" ? [r, r + 4, r + 7] : [r, third, fifth];
      // lyre: a rolling arpeggio in eighths
      const pattern = [tones[0], tones[2], tones[0] + 12, tones[1] + 12, tones[2] + 12, tones[1] + 12, tones[0] + 12, tones[2]];
      pattern.forEach((m, k) => mixInto(out, pluck(midi(m), 2.2, 0.9965, 0.4), t0 + k * beat / 2, k === 0 ? 0.55 : 0.4));
      // bass string on the root
      mixInto(out, pluck(midi(r - 12), 3, 0.998, 0.2), t0, 0.5);
      // a soft pad holding the chord
      mixInto(out, saw(midi(tones[0]), bar + 0.4, 700, 0.4, 0.4, [-0.004, 0.005]), t0, 0.07);
      mixInto(out, saw(midi(tones[2]), bar + 0.4, 700, 0.4, 0.4, [-0.004, 0.005]), t0, 0.05);
      // frame drum: low on 1 and 3, a light tap on the and of 2
      if (b >= 4) {
        mixInto(out, drum(0.5, 130, 70, 0.1), t0, 0.35);
        mixInto(out, drum(0.5, 130, 70, 0.1), t0 + 2 * beat, 0.25);
        mixInto(out, tap(0.12, 2200, 0.02), t0 + 1.5 * beat, 0.12);
        mixInto(out, tap(0.12, 2200, 0.02), t0 + 3.5 * beat, 0.08);
      }
    }
    for (const [startBar, mel] of [[4, A], [8, B], [16, A], [20, B]]) {
      phrase(out, mel, startBar * bar, beat, (f, s) => flute(f, s), 0.32);
    }
    return reverb(lowpass(out, 5200), 0.28, 0.85);
  },

  battle() {
    const bpm = 138, beat = 60 / bpm, bar = beat * 4;
    const prog = ["Dm", "Dm", "Bb", "C", "Dm", "Dm", "Gm", "A"];
    const bars = 32;
    const out = buf(bars * bar + 3);
    const M1 = [["D4", 1], ["A4", 2], ["A4", 0.5], ["Bb4", 0.5], ["A4", 1], ["G4", 1], ["F4", 1], ["E4", 1],
      ["F4", 1.5], ["G4", 0.5], ["A4", 1], ["Bb4", 1], ["C5", 3], ["G4", 1]];
    const M2 = [["A4", 1], ["D5", 2], ["C5", 0.5], ["Bb4", 0.5], ["A4", 2], ["F4", 1], ["A4", 1],
      ["G4", 1], ["Bb4", 1], ["D5", 1], ["C5", 0.5], ["Bb4", 0.5], ["A4", 4]];
    for (let b = 0; b < bars; b++) {
      const t0 = b * bar;
      const chord = prog[b % 8];
      const tones = chord === "A" ? (() => { const r = 12 * 4 + 9; return [r, r + 4, r + 7]; })() : chordNotes(chord, 3);
      const root = tones[0] - 12;
      // string ostinato in eighths, with the Phrygian half step above the root
      const ost = [0, 0, 12, 0, 1, 0, 3, 0];
      ost.forEach((o, k) => mixInto(out, saw(midi(root + o), beat / 2 * 0.9, 1400, 0.004, 0.05, [-0.003, 0.003]), t0 + k * beat / 2, 0.16));
      // drums: big hits on 1, the and of 2 and 3; snare on 2 and 4; a fill every fourth bar
      mixInto(out, drum(0.7, 110, 45, 0.2), t0, 0.7);
      mixInto(out, drum(0.7, 110, 45, 0.2), t0 + 1.5 * beat, 0.45);
      mixInto(out, drum(0.7, 110, 45, 0.2), t0 + 2 * beat, 0.6);
      mixInto(out, tap(0.2, 1500, 0.05), t0 + beat, 0.3);
      mixInto(out, tap(0.2, 1500, 0.05), t0 + 3 * beat, 0.3);
      if (b % 4 === 3) {
        for (let k = 0; k < 4; k++) mixInto(out, drum(0.4, 160, 70, 0.08), t0 + 3 * beat + k * beat / 4, 0.35 + k * 0.08);
      }
      // brass: a stab on each bar from bar 17, the chord held at the end of each phrase
      if (b >= 16) {
        for (const m of tones) mixInto(out, saw(midi(m), beat * 0.6, 2600, 0.01, 0.15, [-0.004, 0, 0.005]), t0, 0.12);
        mixInto(out, choir(tones.map((m) => midi(m)), bar + 0.3, 0.3), t0, 0.06);
      }
    }
    for (const [startBar, mel] of [[8, M1], [12, M2], [24, M1], [28, M2]]) {
      phrase(out, mel, startBar * bar, beat, (f, s) => saw(f, s, 2200, 0.03, 0.12, [-0.004, 0.004]), 0.26);
      phrase(out, mel, startBar * bar, beat, (f, s) => saw(f / 2, s, 900, 0.03, 0.12, [0]), 0.12);
    }
    return reverb(lowpass(out, 8000), 0.18, 0.8);
  },

  sanctuary() {
    const bpm = 66, beat = 60 / bpm, bar = beat * 4;
    const prog = ["Dm", "Bb", "F", "C", "Gm", "Dm", "Bb", "A"];
    const bars = 16;
    const out = buf(bars * bar + 4);
    for (let b = 0; b < bars; b++) {
      const t0 = b * bar;
      const chord = prog[Math.floor(b / 2) % 8];
      const tones = chord === "A" ? (() => { const r = 12 * 4 + 9; return [r, r + 4, r + 7]; })() : chordNotes(chord, 3);
      if (b % 2 === 0) {
        mixInto(out, choir(tones.map((m) => midi(m)), bar * 2 + 0.6, 0.9), t0, 0.22);
        mixInto(out, bell(midi(tones[0] + 12), 4, 1.4), t0, 0.35);
        mixInto(out, saw(midi(tones[0] - 24), bar * 2 + 0.5, 300, 0.8, 0.8, [-0.002, 0.002]), t0, 0.25);
      }
      // a high bell answers on the third beat
      mixInto(out, bell(midi(tones[(b % 3)] + 24), 3, 0.9), t0 + 2 * beat, 0.14);
      if (b % 4 === 3) mixInto(out, drum(1.2, 70, 40, 0.5), t0 + 3 * beat, 0.3); // a distant timpani
    }
    return reverb(lowpass(out, 6000), 0.4, 0.88);
  },
};

const only = process.argv[2];
for (const [name, make] of Object.entries(tracks)) {
  if (!only || only === name) save(name, make());
}
