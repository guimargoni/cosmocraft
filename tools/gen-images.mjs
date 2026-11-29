// Generates the Cosmocraft art with the OpenAI Images API.
// Usage (from the project root):  node tools/gen-images.mjs
// Needs the OPENAI_API_KEY environment variable. Images already generated are skipped.
// Raw 1024px images go to tools/out/raw; tools/ResizeArt.java copies them into the mod assets.
import { mkdir, writeFile, access } from "node:fs/promises";
import path from "node:path";

const MODEL = process.env.COSMO_IMAGE_MODEL || "gpt-image-2";
const OUT = "tools/out/raw";
const KEY = process.env.OPENAI_API_KEY;
if (!KEY) {
  console.error("OPENAI_API_KEY is not set");
  process.exit(1);
}

const STYLE = "1980s Toei anime cel-shaded style, Saint Seiya (Os Cavaleiros do Zodiaco) look, clean bold lines, vivid colors";

const portraits = [
  ["pegasus", "Seiya, the Pegasus Bronze Saint", "silver-white Pegasus cloth with winged helmet tiara and red gem, brown messy hair", "light blue and white cosmo aura with streaks of meteors"],
  ["dragon", "Shiryu, the Dragon Bronze Saint", "emerald green Dragon cloth with round dragon shield, long straight black hair", "emerald green cosmo aura shaped like a chinese dragon"],
  ["cygnus", "Hyoga, the Cygnus Bronze Saint", "white and light blue Cygnus swan cloth with swan wing shoulder, blond hair", "icy white cosmo aura with snow crystals"],
  ["andromeda", "Shun, the Andromeda Bronze Saint", "pink Andromeda cloth with chains around the arms, green hair, gentle face", "pink cosmo aura with glowing chains and a nebula"],
  ["phoenix", "Ikki, the Phoenix Bronze Saint", "dark navy and orange-gold Phoenix cloth with flame-shaped helmet, dark spiky hair, scar between the eyes", "orange and red fire aura shaped like a phoenix bird"],
  ["aries", "Mu, the Aries Gold Saint", "shining gold Aries cloth with curled ram horns helmet, long lavender hair, two dots on the forehead", "golden cosmo aura full of stardust"],
  ["taurus", "Aldebaran, the Taurus Gold Saint", "massive gold Taurus cloth with big bull horns helmet, tall muscular, arms crossed", "golden cosmo aura like a charging bull"],
  ["gemini", "Saga, the Gemini Gold Saint", "gold Gemini cloth with the two-faced helmet, long blue hair, serious expression", "golden and purple cosmo aura with a swirling galaxy"],
];

const masterPrompt = {
  name: "master_portrait",
  prompt: `Bust portrait of the Grand Pope of the Sanctuary from Saint Seiya: dark navy blue robe, ornate golden helmet with a dark mask covering the face, red jewels, mysterious and solemn, dark purple background with stars, ${STYLE}, square composition, no text`,
  fallback: `Bust portrait of a mysterious ancient Greek high priest: dark navy blue robe, ornate golden helmet with a dark mask covering the face, red jewels, solemn, dark purple starry background, 1980s anime cel-shaded style, square composition, no text`,
  quality: "medium",
};

// [id, what happens, main color]
const techniques = [
  ["pegasus_meteor", "a fist throwing dozens of light-blue meteor streaks forward", "light blue and white"],
  ["pegasus_rush", "a warrior dashing forward leaving a trail of glowing white feathers", "light blue and white"],
  ["pegasus_comet", "a huge glowing blue sphere with a comet tail", "blue"],
  ["pegasus_rolling_crash", "two figures spinning upward in a spiral of light", "light blue"],
  ["pegasus_burning_cosmo", "a burning blue cosmo aura with the Pegasus constellation behind", "blue and gold"],
  ["dragon_rising_dragon", "an uppercut fist with a green chinese dragon rising from it", "emerald green"],
  ["dragon_shield", "a round green dragon shield reflecting energy", "emerald green"],
  ["dragon_flying_dragon", "a warrior flying forward as a green streak with a dragon head", "emerald green"],
  ["dragon_awakening", "a glowing green dragon tattoo on a muscular back", "emerald green"],
  ["dragon_hundred_dragons", "a hundred green dragons charging forward from a waterfall", "emerald green"],
  ["cygnus_diamond_dust", "a fist releasing a blast of sparkling diamond ice crystals", "icy white and cyan"],
  ["cygnus_aurora_thunder", "a beam with northern lights colors", "cyan, magenta and green"],
  ["cygnus_ice_coffin", "a person trapped inside a giant ice crystal coffin", "icy cyan"],
  ["cygnus_ice_hurricane", "a white ice tornado with crystals", "white and cyan"],
  ["cygnus_aurora_execution", "two joined hands above a head firing a giant beam of absolute zero", "white and ice blue"],
  ["andromeda_nebula_chain", "a glowing pink chain shooting straight forward", "pink"],
  ["andromeda_rolling_defense", "a pink chain spinning in a circle as a shield", "pink"],
  ["andromeda_thunder_wave", "a pink chain zigzagging like lightning", "pink and white"],
  ["andromeda_chain_net", "a web of pink chains spreading on the ground", "pink"],
  ["andromeda_nebula_storm", "a pink nebula storm vortex", "pink and purple"],
  ["phoenix_phoenix_wing", "a phoenix bird of fire flying forward", "orange and red"],
  ["phoenix_flaming_rush", "a warrior dashing leaving a line of fire", "orange"],
  ["phoenix_phantom_fist", "a pointing finger firing a thin purple illusion ray at a head", "purple"],
  ["phoenix_phoenix_flames", "a ring of flames rising around a figure", "orange and red"],
  ["phoenix_rebirth", "a phoenix rising from ashes", "orange and gold"],
  ["aries_stardust_revolution", "a storm of golden stars thrown from open hands", "gold"],
  ["aries_crystal_wall", "a transparent crystal wall glowing", "lavender and gold"],
  ["aries_teleport", "a figure vanishing into golden sparkles", "gold and lavender"],
  ["aries_crystal_net", "a net of glowing crystal threads", "lavender"],
  ["aries_starlight_extinction", "a sea of starlight wiping everything away", "gold and white"],
  ["taurus_great_horn", "a giant bull horn shape of golden pressure blasting forward", "gold"],
  ["taurus_bull_stance", "a muscular warrior with crossed arms standing firm", "gold"],
  ["taurus_bull_charge", "a golden bull charging forward", "gold"],
  ["taurus_titans_nova", "a fist punching the ground making a golden shockwave", "gold and orange"],
  ["taurus_supreme_great_horn", "three huge golden horn waves", "gold"],
  ["gemini_demon_emperor_fist", "a thin ray going into a head, eyes glowing evil", "purple and gold"],
  ["gemini_labyrinth", "an endless mirror labyrinth", "purple and gold"],
  ["gemini_another_dimension", "a dark rift in space swallowing a figure", "dark purple"],
  ["gemini_golden_triangle", "a glowing golden triangle portal", "gold"],
  ["gemini_galaxian_explosion", "planets and a galaxy exploding between two raised hands", "gold, purple and white"],
];

const jobs = [];
for (const [id, who, cloth, aura] of portraits) {
  jobs.push({
    name: `portrait_${id}`,
    prompt: `Bust portrait of ${who}, ${cloth}, ${aura}, dark starry night sky background, heroic expression, ${STYLE}, square composition, no text`,
    fallback: `Bust portrait of a young heroic warrior wearing ${cloth}, ${aura}, dark starry night sky background, 1980s anime cel-shaded style, square composition, no text`,
    quality: "medium",
  });
}
jobs.push(masterPrompt);
jobs.push({
  name: "guide_portrait",
  prompt: `Bust portrait of a young Sanctuary foot soldier from Saint Seiya: simple bronze helmet, red cape, leather and bronze armor, friendly expression, Greek temple columns in the background at sunset, ${STYLE}, square composition, no text`,
  fallback: `Bust portrait of a young ancient Greek temple guard: simple bronze helmet, red cape, leather and bronze armor, friendly expression, temple columns at sunset, 1980s anime cel-shaded style, square composition, no text`,
  quality: "medium",
});

for (const [id, what, color] of techniques) {
  jobs.push({
    name: `technique_${id}`,
    prompt: `Square fantasy game ability icon: ${what}, glowing ${color} energy, dark navy background, bold readable silhouette centered, 1980s anime style, no text, no border`,
    fallback: `Square fantasy game ability icon: ${what}, glowing ${color} energy, dark navy background, bold readable silhouette centered, no text, no border`,
    quality: "low",
  });
}

async function exists(file) {
  try {
    await access(file);
    return true;
  } catch {
    return false;
  }
}

async function generate(prompt, quality) {
  const res = await fetch("https://api.openai.com/v1/images/generations", {
    method: "POST",
    headers: { "Content-Type": "application/json", Authorization: `Bearer ${KEY}` },
    body: JSON.stringify({ model: MODEL, prompt, size: "1024x1024", quality, n: 1 }),
  });
  const body = await res.json();
  if (!res.ok) {
    const err = new Error(body?.error?.message || res.statusText);
    err.code = body?.error?.code;
    throw err;
  }
  return Buffer.from(body.data[0].b64_json, "base64");
}

async function run(job) {
  const file = path.join(OUT, `${job.name}.png`);
  if (await exists(file)) {
    return `skip ${job.name}`;
  }
  try {
    await writeFile(file, await generate(job.prompt, job.quality));
    return `ok ${job.name}`;
  } catch (e) {
    try {
      await writeFile(file, await generate(job.fallback, job.quality));
      return `ok (fallback) ${job.name} — first try: ${e.message}`;
    } catch (e2) {
      return `FAILED ${job.name}: ${e2.message}`;
    }
  }
}

await mkdir(OUT, { recursive: true });
const queue = [...jobs];
const results = [];
await Promise.all(
  Array.from({ length: 4 }, async () => {
    while (queue.length) {
      const job = queue.shift();
      const r = await run(job);
      console.log(r);
      results.push(r);
    }
  })
);
console.log(`done: ${results.filter((r) => r.startsWith("ok")).length} generated, ${results.filter((r) => r.startsWith("FAILED")).length} failed`);
