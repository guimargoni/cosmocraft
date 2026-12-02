// Procedural sound effects for Cosmocraft. No samples: everything is synthesized here
// (oscillators, noise, filters, envelopes, reverb), written as WAV and converted to OGG with ffmpeg.
// Usage (project root):  node tools/synth-sounds.mjs
import { writeFileSync, mkdirSync, rmSync } from "node:fs";
import { execFileSync } from "node:child_process";
import path from "node:path";

const SR = 44100;
const OUT = "src/main/resources/assets/cosmocraft/sounds";
const TMP = "tools/out/wav";
mkdirSync(OUT, { recursive: true });
mkdirSync(TMP, { recursive: true });

// ---------------------------------------------------------------- basics
let seed = 12345;
const rand = () => ((seed = (seed * 1664525 + 1013904223) >>> 0) / 4294967296);
const noise = () => rand() * 2 - 1;
const buf = (sec) => new Float32Array(Math.round(sec * SR));
const TAU = Math.PI * 2;
const lerp = (a, b, t) => a + (b - a) * t;
const clamp = (v, a, b) => Math.max(a, Math.min(b, v));

/** Mixes src into dst starting at sec, with gain. */
function mix(dst, src, at = 0, gain = 1) {
  const o = Math.round(at * SR);
  for (let i = 0; i < src.length && i + o < dst.length; i++) dst[i + o] += src[i] * gain;
  return dst;
}

/** Envelope: attack, then exponential decay with the given half-life (seconds). */
function envExp(sec, attack, decay) {
  const b = buf(sec);
  for (let i = 0; i < b.length; i++) {
    const t = i / SR;
    b[i] = t < attack ? t / attack : Math.pow(0.5, (t - attack) / decay);
  }
  return b;
}

/** Envelope from points [[t, v], ...] with linear segments. */
function envPts(sec, pts) {
  const b = buf(sec);
  for (let i = 0; i < b.length; i++) {
    const t = i / SR;
    let v = pts[pts.length - 1][1];
    for (let k = 0; k < pts.length - 1; k++) {
      if (t >= pts[k][0] && t <= pts[k + 1][0]) {
        v = lerp(pts[k][1], pts[k + 1][1], (t - pts[k][0]) / (pts[k + 1][0] - pts[k][0] || 1));
        break;
      }
    }
    b[i] = v;
  }
  return b;
}

const mul = (a, b) => a.map((v, i) => v * (b[i] ?? 0));

/** Oscillator with a frequency function f(t). */
function osc(sec, f, type = "sine", phase0 = 0) {
  const b = buf(sec);
  let ph = phase0;
  for (let i = 0; i < b.length; i++) {
    const t = i / SR;
    ph += f(t) / SR;
    const p = ph - Math.floor(ph);
    b[i] = type === "sine" ? Math.sin(TAU * p)
      : type === "saw" ? 2 * p - 1
      : type === "square" ? (p < 0.5 ? 1 : -1)
      : 1 - 4 * Math.abs(p - 0.5); // triangle
  }
  return b;
}

/** FM bell / metal: carrier with modulator at a non-integer ratio. */
function bell(sec, freq, ratio = 1.4, index = 3, decay = 0.3) {
  const b = buf(sec);
  for (let i = 0; i < b.length; i++) {
    const t = i / SR;
    const env = Math.pow(0.5, t / decay);
    b[i] = Math.sin(TAU * freq * t + index * env * Math.sin(TAU * freq * ratio * t)) * env;
  }
  return b;
}

function whiteNoise(sec) {
  const b = buf(sec);
  for (let i = 0; i < b.length; i++) b[i] = noise();
  return b;
}

/** One-pole low-pass with cutoff function c(t) in Hz. */
function lowpass(src, c) {
  const out = new Float32Array(src.length);
  let y = 0;
  for (let i = 0; i < src.length; i++) {
    const fc = typeof c === "function" ? c(i / SR) : c;
    const a = 1 - Math.exp(-TAU * fc / SR);
    y += a * (src[i] - y);
    out[i] = y;
  }
  return out;
}

function highpass(src, c) {
  const lp = lowpass(src, c);
  return src.map((v, i) => v - lp[i]);
}

/** Resonant band-pass (state variable filter). */
function bandpass(src, c, q = 4) {
  const out = new Float32Array(src.length);
  let low = 0, band = 0;
  for (let i = 0; i < src.length; i++) {
    const fc = typeof c === "function" ? c(i / SR) : c;
    const f = 2 * Math.sin(Math.PI * clamp(fc, 20, SR / 4) / SR);
    const high = src[i] - low - band / q;
    band += f * high;
    low += f * band;
    out[i] = band;
  }
  return out;
}

/** Soft saturation for weight. */
const drive = (src, amount = 2) => src.map((v) => Math.tanh(v * amount) / Math.tanh(amount));

/** Small Schroeder reverb. */
function reverb(src, mixAmount = 0.3, room = 0.82, tailSec = 1.2) {
  const len = src.length + Math.round(tailSec * SR);
  const dry = new Float32Array(len);
  dry.set(src);
  const wet = new Float32Array(len);
  for (const d of [1557, 1617, 1491, 1422]) {
    const line = new Float32Array(d);
    let idx = 0;
    for (let i = 0; i < len; i++) {
      const y = line[idx];
      line[idx] = dry[i] + y * room;
      wet[i] += y * 0.25;
      idx = (idx + 1) % d;
    }
  }
  for (const d of [225, 556]) {
    const line = new Float32Array(d);
    let idx = 0;
    for (let i = 0; i < len; i++) {
      const bufv = line[idx];
      const y = -wet[i] + bufv;
      line[idx] = wet[i] + bufv * 0.5;
      wet[i] = y;
      idx = (idx + 1) % d;
    }
  }
  return dry.map((v, i) => v * (1 - mixAmount) + wet[i] * mixAmount);
}

function normalize(src, peak = 0.9) {
  let m = 0;
  for (const v of src) m = Math.max(m, Math.abs(v));
  const g = m > 0 ? peak / m : 1;
  // short fade at both ends against clicks
  const out = src.map((v) => v * g);
  const f = Math.min(200, out.length >> 2);
  for (let i = 0; i < f; i++) {
    out[i] *= i / f;
    out[out.length - 1 - i] *= i / f;
  }
  return out;
}

function save(name, src) {
  const data = normalize(src);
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
  for (let i = 0; i < data.length; i++) bytes.writeInt16LE(Math.round(clamp(data[i], -1, 1) * 32767), 44 + i * 2);
  const wav = path.join(TMP, `${name}.wav`);
  writeFileSync(wav, bytes);
  execFileSync("ffmpeg", ["-y", "-loglevel", "error", "-i", wav, "-c:a", "libvorbis", "-q:a", "6", path.join(OUT, `${name}.ogg`)]);
  console.log(`${name}.ogg  ${(data.length / SR).toFixed(2)}s`);
}

// ---------------------------------------------------------------- building blocks

/** Air whoosh: band-passed noise sweeping between two frequencies. */
function whoosh(sec, f0, f1, q = 2) {
  const n = whiteNoise(sec);
  const sweep = bandpass(n, (t) => f0 * Math.pow(f1 / f0, t / sec), q);
  return mul(sweep, envPts(sec, [[0, 0], [sec * 0.35, 1], [sec, 0]]));
}

/** Low boom: falling sine with saturation. */
function boom(sec, f0 = 90, f1 = 35, decay = 0.25) {
  const s = osc(sec, (t) => f1 + (f0 - f1) * Math.exp(-t * 8));
  return drive(mul(s, envExp(sec, 0.004, decay)), 2.5);
}

/** Bright sparkles: random short high pings. */
function sparkle(sec, count, lo = 2500, hi = 7000, gain = 0.25) {
  const out = buf(sec);
  for (let k = 0; k < count; k++) {
    const at = rand() * sec * 0.85;
    const f = lo + rand() * (hi - lo);
    mix(out, mul(osc(0.18, () => f), envExp(0.18, 0.002, 0.03)), at, gain * (0.5 + rand() * 0.5));
  }
  return out;
}

/** Choir-like pad: detuned saws through a soft filter. */
function pad(sec, freqs, cutoff = 1800) {
  const out = buf(sec);
  for (const f of freqs) {
    for (const d of [-0.006, 0, 0.007]) {
      mix(out, osc(sec, () => f * (1 + d), "saw", rand()), 0, 0.12);
    }
  }
  return lowpass(lowpass(out, cutoff), cutoff * 1.5);
}

/**
 * A piece of cloth locking on the body, in the spirit of the anime (our own synthesis, no recorded audio): a sharp
 * click, a bright metal "shing" of inharmonic partials that rings and shimmers, and a short heavy clunk under it.
 */
function clothLock(pitch = 1) {
  const sec = 0.9;
  const out = buf(sec);
  // the click of the plates meeting
  mix(out, mul(highpass(whiteNoise(0.012), 4000), envExp(0.012, 0.0005, 0.003)), 0, 1.0);
  // the ring of the metal: partials of a struck plate, the high ones die first
  const base = 1350 * pitch;
  [[1, 0.5, 0.22], [2.76, 0.35, 0.14], [5.4, 0.22, 0.08], [8.93, 0.12, 0.05], [1.5, 0.25, 0.3]].forEach(([r, g, d]) => {
    mix(out, mul(osc(sec, (t) => base * r * (1 + 0.004 * Math.sin(t * 38))), envExp(sec, 0.001, d)), 0.002, g);
  });
  // the "shhh" of the metal sliding into place just before
  mix(out, mul(bandpass(whiteNoise(0.09), (t) => 5000 + 3000 * t / 0.09, 2), envPts(0.09, [[0, 0], [0.07, 1], [0.09, 0]])), 0, 0.35);
  // the clunk of the weight
  mix(out, boom(0.25, 170 * pitch, 80 * pitch, 0.05), 0.003, 0.55);
  return out;
}

// ---------------------------------------------------------------- the sounds

const sounds = {
  // Preparation: Cosmo gathering
  charge() {
    // air gathering around the body: rising wind swell, a low hum and a little shimmer (no electronic whine)
    const sec = 0.8;
    const swell = mul(bandpass(whiteNoise(sec), (t) => 400 + 1800 * t / sec, 1.2), envPts(sec, [[0, 0], [0.65, 1], [sec, 0]]));
    const hum = mul(lowpass(whiteNoise(sec), 140), envPts(sec, [[0, 0], [0.6, 0.9], [sec, 0]]));
    return reverb(mix(mix(swell, hum, 0, 1.2), sparkle(sec, 8, 3000, 7000, 0.12), 0, 1), 0.25, 0.8, 0.5);
  },
  charge_ultimate() {
    const sec = 1.6;
    const choir = mul(pad(sec, [220, 261.6, 329.6, 440, 523.3], 2200), envPts(sec, [[0, 0], [1.3, 1], [sec, 0.2]]));
    const rise = mul(bandpass(whiteNoise(sec), (t) => 300 + 2500 * t / sec, 1.0), envPts(sec, [[0, 0], [1.4, 0.7], [sec, 0]]));
    const rumble = mul(lowpass(whiteNoise(sec), 120), envPts(sec, [[0, 0], [1.5, 0.8], [sec, 0]]));
    return reverb(mix(mix(mix(choir, rise, 0), rumble, 0, 1.5), sparkle(sec, 25, 2500, 7000, 0.15)), 0.4, 0.86, 1.5);
  },
  ultimate_sting() {
    const sec = 1.4;
    const stab = mul(pad(sec, [130.8, 196, 261.6, 311.1, 392], 4000), envExp(sec, 0.005, 0.25));
    return reverb(mix(mix(stab, boom(sec, 110, 30, 0.35), 0, 1.2), whoosh(0.5, 4000, 300, 1.5), 0, 0.5), 0.35, 0.85, 1.5);
  },
  cosmo_burst() {
    const sec = 0.9;
    return reverb(mix(mix(whoosh(sec, 3000, 200, 1.5), boom(sec, 80, 35, 0.2), 0, 1.3), sparkle(0.4, 8), 0, 0.6), 0.25, 0.8, 0.6);
  },

  // Execution
  meteor_shot() {
    // a fist cutting the air: short whoosh plus a soft body thump
    const sec = 0.16;
    const swish = mul(bandpass(whiteNoise(sec), (t) => 1800 - 6000 * t, 1.5), envExp(sec, 0.004, 0.035));
    const thump = mul(osc(sec, (t) => 140 - 300 * t), envExp(sec, 0.002, 0.025));
    return mix(swish, thump, 0, 0.7);
  },
  dash() {
    return whoosh(0.4, 2600, 350, 1.8);
  },
  dodge() {
    return mix(whoosh(0.22, 4000, 900, 2.5), sparkle(0.2, 4, 4000, 8000, 0.3));
  },
  jump() {
    // a burst of air under the feet
    return mix(whoosh(0.32, 600, 2400, 1.4), boom(0.3, 120, 60, 0.04), 0, 0.5);
  },
  beam() {
    // rushing energy: a roaring wind with a deep rumble, no tones
    const sec = 1.3;
    const roar = mul(lowpass(whiteNoise(sec), (t) => 900 + 500 * Math.sin(TAU * 3 * t)), envPts(sec, [[0, 0], [0.06, 1], [1.0, 0.85], [sec, 0]]));
    const air = mul(bandpass(whiteNoise(sec), 2200, 1.2), envPts(sec, [[0, 0], [0.08, 0.5], [1.1, 0.4], [sec, 0]]));
    const rumble = mul(lowpass(whiteNoise(sec), 90), envPts(sec, [[0, 0], [0.1, 1], [sec, 0]]));
    return drive(mix(mix(roar, air, 0, 0.6), rumble, 0, 1.6), 1.4);
  },
  beam_big() {
    const sec = 2.2;
    const roar = mul(lowpass(whiteNoise(sec), (t) => 700 + 400 * Math.sin(TAU * 2 * t)), envPts(sec, [[0, 0], [0.08, 1], [1.7, 0.8], [sec, 0]]));
    const rumble = mul(lowpass(whiteNoise(sec), 70), envPts(sec, [[0, 0], [0.12, 1], [sec, 0]]));
    return reverb(drive(mix(mix(roar, rumble, 0, 2.0), boom(sec, 70, 28, 0.5), 0, 1.0), 1.6), 0.3, 0.85, 1.0);
  },
  frost_wind() {
    // icy gust full of glittering crystals (Diamond Dust)
    const sec = 0.9;
    const gust = mul(bandpass(whiteNoise(sec), (t) => 2500 - 1200 * t, 0.9), envPts(sec, [[0, 0], [0.12, 1], [0.6, 0.6], [sec, 0]]));
    return reverb(mix(gust, sparkle(sec, 30, 3500, 9000, 0.22)), 0.3, 0.8, 0.6);
  },
  ice() {
    const sec = 0.9;
    const out = buf(sec);
    for (let k = 0; k < 14; k++) mix(out, bell(0.5, 1800 + rand() * 4500, 2.76, 1.5, 0.08), rand() * 0.5, 0.25);
    return reverb(mix(out, mul(highpass(whiteNoise(sec), 6000), envExp(sec, 0.01, 0.15)), 0, 0.3), 0.35, 0.8, 0.8);
  },
  freeze() {
    const sec = 0.7;
    const crack = buf(sec);
    for (let k = 0; k < 30; k++) mix(crack, mul(highpass(whiteNoise(0.012), 1500), envExp(0.012, 0.0005, 0.003)), rand() * 0.5, 0.6 + rand() * 0.4);
    return reverb(mix(crack, mul(osc(sec, (t) => 2400 - 1800 * t / sec), envExp(sec, 0.01, 0.15)), 0, 0.3), 0.3, 0.75, 0.5);
  },
  shatter() {
    const sec = 0.9;
    const out = buf(sec);
    for (let k = 0; k < 40; k++) mix(out, bell(0.3, 2500 + rand() * 5000, 3.1, 2, 0.04), rand() * 0.35, 0.3);
    return reverb(mix(out, boom(0.5, 150, 60, 0.08), 0, 0.6), 0.3, 0.78, 0.6);
  },
  fire() {
    const sec = 1.1;
    const roar = mul(lowpass(whiteNoise(sec), (t) => 500 + 900 * Math.sin(Math.PI * t / sec)), envPts(sec, [[0, 0], [0.15, 1], [0.8, 0.7], [sec, 0]]));
    const tremolo = roar.map((v, i) => v * (0.75 + 0.25 * Math.sin(TAU * 13 * i / SR)));
    const crackle = buf(sec);
    for (let k = 0; k < 25; k++) mix(crackle, mul(whiteNoise(0.006), envExp(0.006, 0.0005, 0.002)), rand() * sec, 0.5);
    return mix(drive(tremolo, 1.5), crackle, 0, 0.5);
  },
  chain() {
    const sec = 0.6;
    const out = buf(sec);
    [0, 0.07, 0.15, 0.26].forEach((at, k) => mix(out, bell(0.3, 1200 + k * 230, 2.41, 4, 0.05), at, 0.6 - k * 0.1));
    return out;
  },
  thunder_zap() {
    const sec = 0.45;
    const buzz = mul(bandpass(whiteNoise(sec), 2500, 1.5), osc(sec, () => 55, "square"));
    return mix(mul(buzz, envExp(sec, 0.002, 0.08)), mul(osc(sec, (t) => 900 * Math.exp(-t * 6)), envExp(sec, 0.002, 0.05)), 0, 0.4);
  },
  wind() {
    const sec = 2.2;
    const n = whiteNoise(sec);
    const swirl = bandpass(n, (t) => 500 + 450 * Math.sin(TAU * 0.9 * t) + 300 * Math.sin(TAU * 2.3 * t), 3);
    return reverb(mul(swirl, envPts(sec, [[0, 0], [0.3, 1], [1.8, 0.8], [sec, 0]])), 0.3, 0.8, 0.8);
  },
  dragon_roar() {
    const sec = 1.0;
    const growl = mul(osc(sec, (t) => 95 + 30 * Math.sin(TAU * 3 * t) - 30 * t, "saw"), envPts(sec, [[0, 0], [0.1, 1], [0.7, 0.8], [sec, 0]]));
    const formant = mix(bandpass(growl, 700, 5), bandpass(growl, 1200, 6), 0, 0.7);
    return reverb(mix(drive(formant, 3), lowpass(whiteNoise(sec), 900), 0, 0.15), 0.3, 0.8, 0.7);
  },
  heartbeat() {
    const sec = 0.9;
    const out = buf(sec);
    mix(out, boom(0.25, 70, 40, 0.05), 0, 1);
    mix(out, boom(0.25, 65, 38, 0.05), 0.22, 0.8);
    return out;
  },

  // Impact
  impact_light() {
    const sec = 0.3;
    return mix(boom(sec, 160, 60, 0.05), mul(highpass(whiteNoise(0.04), 1800), envExp(0.04, 0.001, 0.01)), 0, 0.7);
  },
  impact_heavy() {
    const sec = 1.0;
    const crack = mul(highpass(whiteNoise(0.08), 900), envExp(0.08, 0.001, 0.02));
    return reverb(mix(mix(boom(sec, 110, 30, 0.22), crack, 0, 1.2), whoosh(0.4, 2000, 200, 1), 0, 0.4), 0.3, 0.82, 0.9);
  },
  explosion_cosmic() {
    const sec = 2.4;
    const body = mix(boom(sec, 100, 25, 0.45), mul(lowpass(whiteNoise(sec), (t) => 3000 * Math.exp(-t * 2) + 150), envExp(sec, 0.005, 0.35)), 0, 1.3);
    return reverb(mix(drive(body, 2), sparkle(sec, 50, 2000, 9000, 0.18)), 0.4, 0.88, 2.0);
  },
  guard_block() {
    return mix(boom(0.35, 200, 90, 0.04), bell(0.35, 600, 1.7, 2, 0.05), 0, 0.5);
  },
  counter() {
    const sec = 0.8;
    return reverb(mix(mix(bell(sec, 880, 2.0, 5, 0.12), bell(sec, 1320, 1.5, 3, 0.1), 0, 0.6), whoosh(0.3, 5000, 1500, 3), 0, 0.5), 0.3, 0.8, 0.7);
  },
  landing() {
    return reverb(mix(boom(0.8, 90, 30, 0.12), whoosh(0.5, 300, 2500, 1), 0, 0.6), 0.25, 0.8, 0.6);
  },

  // Armor, progression, world
  armor_assemble() {
    // the whole cloth closing on the body: four pieces lock on one after the other, higher each time, then the cloth
    // shines (a bright chord and sparkles)
    const sec = 2.0;
    const out = buf(sec);
    [0, 0.16, 0.3, 0.42].forEach((at, k) => mix(out, clothLock(0.85 + k * 0.1), at, 0.8));
    mix(out, mul(bandpass(whiteNoise(0.6), (t) => 600 + 4000 * t / 0.6, 1.5), envPts(0.6, [[0, 0], [0.5, 0.5], [0.6, 0]])), 0, 0.4);
    [784, 987.8, 1174.7, 1568].forEach((f, k) => mix(out, bell(1.2, f, 3.5, 1.2, 0.35), 0.56 + k * 0.03, 0.3));
    mix(out, sparkle(1.2, 35, 3500, 9500, 0.14), 0.56);
    return reverb(out, 0.38, 0.86, 1.4);
  },
  cloth_lock() {
    return reverb(clothLock(1), 0.3, 0.84, 0.9);
  },
  cosmo_aura() {
    // the Cosmo lit around the body: a deep "vwoom" rising, air streaming up, a soft shining choir over it
    const sec = 1.6;
    const out = buf(sec);
    const hum = mul(drive(osc(sec, (t) => 55 + 30 * Math.min(1, t / 0.5), "saw"), 1.5), envPts(sec, [[0, 0], [0.25, 1], [0.9, 0.7], [sec, 0]]));
    mix(out, lowpass(lowpass(hum, 260), 300), 0, 0.9);
    mix(out, mul(bandpass(whiteNoise(sec), (t) => 300 + 2600 * Math.min(1, t / 0.7), 1.1), envPts(sec, [[0, 0], [0.5, 1], [sec, 0]])), 0, 0.8);
    mix(out, mul(pad(sec, [329.6, 493.9, 659.3, 987.8], 2600), envPts(sec, [[0, 0], [0.45, 0.8], [sec, 0]])), 0, 0.55);
    mix(out, sparkle(sec, 14, 3500, 8000, 0.1), 0.2);
    return reverb(out, 0.4, 0.86, 1.2);
  },
  urn_land() {
    // the Pandora box hits the ground: a heavy thud and a low metal ring
    const sec = 1.2;
    const out = buf(sec);
    mix(out, boom(0.7, 120, 40, 0.18), 0, 1.0);
    mix(out, mul(lowpass(whiteNoise(0.15), 900), envExp(0.15, 0.001, 0.04)), 0, 0.6);
    [[220, 0.4, 0.4], [607, 0.25, 0.25], [1188, 0.15, 0.15]].forEach(([f, g, d]) => mix(out, mul(osc(sec, () => f), envExp(sec, 0.002, d)), 0.005, g));
    return reverb(out, 0.35, 0.85, 1.0);
  },
  armor_remove() {
    const sec = 0.9;
    const out = buf(sec);
    mix(out, mul(osc(0.6, (t) => 1200 * Math.pow(0.3, t / 0.6)), envExp(0.6, 0.01, 0.15)), 0, 0.4);
    [0.1, 0.3].forEach((at) => mix(out, bell(0.4, 420, 1.414, 5, 0.06), at, 0.6));
    return reverb(out, 0.3, 0.8, 0.6);
  },
  level_up() {
    const sec = 1.6;
    const out = buf(sec);
    [523.3, 659.3, 784, 1046.5, 1318.5].forEach((f, k) => mix(out, bell(1.2, f, 3.5, 1.5, 0.3), k * 0.09, 0.5));
    mix(out, mul(pad(sec, [261.6, 329.6, 392], 3000), envPts(sec, [[0, 0], [0.5, 0.5], [sec, 0]])), 0, 0.6);
    return reverb(mix(out, sparkle(sec, 25, 3000, 9000, 0.12)), 0.4, 0.86, 1.4);
  },
  teleport() {
    // vanishing in a gust of light: air rush up and sparkles, no sweep tone
    const sec = 0.7;
    return reverb(mix(whoosh(sec, 400, 4500, 1.6), sparkle(sec, 16, 3000, 8000, 0.25), 0, 1), 0.35, 0.82, 0.6);
  },
  statue() {
    const sec = 2.4;
    return reverb(mix(bell(sec, 196, 1.41, 4, 0.6), bell(sec, 392, 2.0, 2, 0.4), 0, 0.4), 0.45, 0.88, 1.8);
  },
  gold_fanfare() {
    const sec = 2.6;
    const out = buf(sec);
    const notes = [[0, 392], [0.14, 523.3], [0.28, 659.3], [0.42, 784]];
    for (const [at, f] of notes) {
      const brass = lowpass(mix(osc(0.5, () => f, "saw"), osc(0.5, () => f * 1.005, "saw"), 0, 0.8), 2500);
      mix(out, mul(brass, envExp(0.5, 0.02, 0.15)), at, 0.5);
    }
    const chord = lowpass(pad(1.8, [523.3, 659.3, 784, 1046.5], 3500), 4000);
    mix(out, mul(chord, envPts(1.8, [[0, 0], [0.08, 1], [1.8, 0]])), 0.6, 1.2);
    mix(out, sparkle(2.0, 40, 3000, 9000, 0.15), 0.6);
    mix(out, boom(1.0, 90, 40, 0.2), 0.6, 0.6);
    return reverb(out, 0.4, 0.87, 1.6);
  },
  roulette_tick() {
    return mix(bell(0.08, 1800, 1.3, 1, 0.01), mul(highpass(whiteNoise(0.02), 3000), envExp(0.02, 0.001, 0.004)), 0, 0.5);
  },
  roulette_reveal() {
    const sec = 1.4;
    const out = buf(sec);
    [659.3, 784, 987.8].forEach((f, k) => mix(out, bell(1.0, f, 3.5, 1.2, 0.3), k * 0.07, 0.5));
    return reverb(mix(out, sparkle(sec, 20)), 0.4, 0.85, 1.2);
  },
  menu_open() {
    const sec = 0.5;
    const lid = mul(lowpass(whiteNoise(sec), 1200), envPts(sec, [[0, 0], [0.05, 0.6], [0.25, 0], [sec, 0]]));
    return reverb(mix(mix(lid, bell(0.4, 880, 3.5, 1, 0.12), 0.18, 0.5), bell(0.4, 1318.5, 3.5, 1, 0.12), 0.26, 0.4), 0.35, 0.8, 0.5);
  },
  star_twinkle() {
    return reverb(sparkle(0.5, 8, 3000, 8000, 0.4), 0.4, 0.8, 0.5);
  },
};

const only = process.argv.slice(2);
for (const [name, make] of Object.entries(sounds)) {
  if (only.length && !only.includes(name)) continue;
  seed = [...name].reduce((a, c) => a * 31 + c.charCodeAt(0), 7) >>> 0;
  save(name, make());
}
rmSync(TMP, { recursive: true, force: true });
