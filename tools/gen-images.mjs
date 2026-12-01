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

// Armor portraits show the constellation drawn in stars (no character faces): decision of 29/11/2026.
const portraits = [
  ["pegasus", "the Pegasus constellation: a winged horse rearing up", "light blue and white"],
  ["dragon", "the Draco constellation: a long chinese dragon coiling upward", "emerald green"],
  ["cygnus", "the Cygnus constellation: a swan with wide open wings", "icy white and cyan"],
  ["andromeda", "the Andromeda constellation: broken chains spiraling around a pink nebula", "pink and violet"],
  ["phoenix", "the Phoenix constellation: a phoenix bird with flaming wings rising", "orange, red and gold"],
  ["aries", "the Aries constellation: a ram head with big curled horns", "gold and lavender"],
  ["taurus", "the Taurus constellation: a charging bull head with huge horns", "gold and amber"],
  ["gemini", "the Gemini constellation: two mirrored twin silhouettes made only of stars, back to back", "gold and purple"],
  ["cancer", "the Cancer constellation: a crab with raised claws drawn in stars over a misty underworld hill", "gold and ghostly green"],
  ["leo", "the Leo constellation: a roaring lion head drawn in stars with lightning around", "gold and electric white"],
  ["virgo", "the Virgo constellation: a serene maiden holding a lotus, drawn in stars", "gold and soft cream"],
  ["capricorn", "the Capricornus constellation: a sea-goat with a raised sword of light, drawn in stars", "gold and silver white"],
  ["aquarius", "the Aquarius constellation: a water bearer pouring a stream of ice crystals from a jar, drawn in stars", "gold and ice blue"],
  ["pisces", "the Pisces constellation: two fishes tied by a ribbon among red roses, drawn in stars", "gold and rose red"],
  ["libra", "the Libra constellation: golden scales of balance drawn in stars, with a waterfall of Rozan behind", "gold and jade green"],
  ["scorpio", "the Scorpius constellation: a scorpion with a curled tail and a red heart star Antares", "gold and scarlet"],
  ["sagittarius", "the Sagittarius constellation: a centaur archer drawing a golden bow, drawn in stars", "gold and white"],
  ["lizard", "the Lacerta constellation: a slender lizard climbing in a zigzag, drawn in stars, with swirling wind", "silver and mint green"],
  ["eagle", "the Aquila constellation: an eagle with wide open wings diving, drawn in stars around one bright star", "silver and warm red"],
  ["crow", "the Corvus constellation: a crow with spread black wings, drawn in stars, black feathers floating", "silver and violet"],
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
  ["cancer_soul_fire", "pale green will-o-wisp flames flying from a pointing hand", "ghostly green"],
  ["cancer_dead_faces", "pale ghost faces circling around a warrior", "ghostly green and grey"],
  ["cancer_soul_grasp", "skeletal ghost hands rising from the ground grabbing", "ghostly green"],
  ["cancer_yomotsu_gate", "a dark hole in the ground with ghost faces rising out of it", "dark green and black"],
  ["cancer_underworld_waves", "a finger pointing and green rings of the underworld tearing a soul out", "green and purple"],
  ["leo_lightning_bolt", "a golden lion made of lightning leaping out of a punch", "gold and white"],
  ["leo_lions_heart", "a roaring golden lion spirit behind a warrior", "gold"],
  ["leo_lightning_fang", "a warrior dashing as a streak of golden lightning with lion claws", "gold and white"],
  ["leo_lightning_plasma", "a web of countless golden lightning bolts spreading in a fan", "gold and white"],
  ["leo_photon_burst", "a tiny bright sun held in a fist about to burst", "white and gold"],
  ["virgo_demon_subjugation", "an open palm releasing a wall of holy light with a lotus", "cream and gold"],
  ["virgo_khan", "a golden sphere barrier around a meditating figure", "gold"],
  ["virgo_six_paths", "six glowing rings of different colors spinning around", "multicolor and gold"],
  ["virgo_spirit_assault", "spirits of light spiraling outward from a meditating figure", "white and gold"],
  ["virgo_treasure_of_heaven", "a giant lotus flower and a turning golden wheel of heaven in the sky", "gold and pink"],
  ["libra_twin_swords", "two crossed golden swords slashing", "gold and jade"],
  ["libra_shield", "a round golden shield with a dragon emblem blocking energy", "gold"],
  ["libra_trident", "a golden trident thrown forward", "gold"],
  ["libra_tri_staff", "a golden three-section staff spinning in a circle", "gold"],
  ["libra_rozan_hundred_dragons", "a hundred golden and green dragons rising from a waterfall", "gold and jade green"],
  ["scorpio_scarlet_needle", "a red fingernail shooting a thin scarlet needle of light", "scarlet red"],
  ["scorpio_restriction", "red rings of light binding a figure", "scarlet"],
  ["scorpio_stinger_dash", "a warrior dashing leaving a scarlet scorpion tail trail", "scarlet"],
  ["scorpio_fourteen_needles", "fourteen red stars forming the scorpion tail", "scarlet and gold"],
  ["scorpio_antares", "a giant red star bursting on a heart", "scarlet"],
  ["sagittarius_golden_arrow", "a golden bow shooting an arrow of light", "gold"],
  ["sagittarius_wings", "big golden wings opening on a warrior back", "gold"],
  ["sagittarius_atomic_thunderbolt", "golden punches like lightning flashes", "gold and white"],
  ["sagittarius_arrow_rain", "arrows of light falling from the sky", "gold"],
  ["sagittarius_arrow_of_justice", "a giant golden arrow crossing the sky with wings", "gold and white"],
  ["lizard_wind_blade", "a hand cutting the air and sending crescent blades of wind", "mint green and white"],
  ["lizard_air_barrier", "a spinning dome of wind around a warrior deflecting energy", "mint green"],
  ["lizard_agility", "a silver warrior sliding low and fast leaving a wind trail", "mint green and silver"],
  ["lizard_marble_tripper", "enemies thrown high into the air by a column of wind rising from a glowing circle on the ground", "mint green"],
  ["lizard_marble_tornado", "a huge white tornado lifting rocks and enemies", "mint green and white"],
  ["eagle_claw", "a fist striking many times like eagle talons, claw shaped streaks of light", "warm red and white"],
  ["eagle_toe_flash", "a flying kick leaving a streak of light shaped like an eagle", "warm red and gold"],
  ["eagle_flight", "light glowing wings of an eagle opening on a warrior back", "warm red and gold"],
  ["eagle_dive", "a warrior diving from the sky onto the ground like an eagle, a shockwave on impact", "warm red"],
  ["eagle_meteor", "a storm of meteors of light ending in a great eagle of fire", "warm red and gold"],
  ["crow_black_feathers", "a fan of sharp black feathers flying forward like daggers", "violet and black"],
  ["crow_flock", "a flock of black crows diving at a target", "violet and black"],
  ["crow_flight", "a warrior gliding forward in a whirl of black feathers", "violet and black"],
  ["crow_black_wing_shaft", "a dark spear of energy shaped like a black wing piercing forward", "violet and black"],
  ["crow_storm", "a whirlwind of hundreds of black crows around a warrior", "violet and black"],
  ["capricorn_excalibur", "an arm turning into a blade of light cutting the air", "silver white and gold"],
  ["capricorn_jumping_stone", "a warrior throwing an enemy high into the air", "gold"],
  ["capricorn_sacred_sword", "a warrior dashing with an arm like a glowing sword", "silver white"],
  ["capricorn_cross_cut", "two crossed slashes of light forming an X", "silver white"],
  ["capricorn_holy_excalibur", "a giant sword of light splitting the ground in two", "white and gold"],
  ["aquarius_diamond_dust", "a fist releasing a blast of glittering ice crystals", "ice blue"],
  ["aquarius_freezing_coffin", "a figure locked in a huge block of ice", "ice blue"],
  ["aquarius_cold_tornado", "an icy whirlwind full of crystals", "ice blue and white"],
  ["aquarius_ice_ring", "a ring of ice crystals closing on the ground", "ice blue"],
  ["aquarius_aurora_execution", "joined hands above a head pouring a giant beam of absolute zero, a crystal jar", "ice blue and aurora green"],
  ["pisces_royal_demon_rose", "red roses flying like darts", "crimson red"],
  ["pisces_rose_thorns", "rose petals whirling around a warrior", "crimson red"],
  ["pisces_piranha_rose", "black roses flying with sharp teeth", "black and crimson"],
  ["pisces_rose_garden", "a carpet of poisonous red roses blooming on the ground", "crimson and dark green"],
  ["pisces_bloody_rose", "a white rose turning red stuck in a heart", "white and blood red"],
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
for (const [id, figure, color] of portraits) {
  jobs.push({
    name: `portrait_${id}`,
    prompt: `Mythological star chart illustration of ${figure}: bright stars connected by thin glowing lines, with a faint elegant drawn outline of the figure over them, ${color} glow, deep night sky with a soft nebula, gold ornamental circle frame, centered, square composition, no people, no faces, no text`,
    fallback: `Star constellation illustration of ${figure}, glowing stars connected by lines with a faint drawn outline, ${color} glow, deep night sky, centered, square, no text`,
    quality: "medium",
  });
}
jobs.push(masterPrompt);

// Portraits of the people met in the story (dialog boxes): [file name, who].
const npcPortraits = [
  ["host_portrait", "a bald stern man in a black butler suit with a white shirt and black tie, announcer of a grand tournament, colosseum in the background"],
  ["villager_smith_portrait", "a strong tanned blacksmith with short black hair and a black beard, leather apron, forge sparks behind him, ancient Greece"],
  ["villager_baker_portrait", "a cheerful young baker woman with long auburn hair, white dress with flour, loaves of bread behind her, ancient Greece"],
  ["villager_fishmonger_portrait", "a friendly middle aged fishmonger with a dark beard and a blue tunic, fishing nets and the sea behind him, ancient Greece"],
  ["villager_tailor_portrait", "a graceful young seamstress with long black hair, blue dress with a golden brooch, colorful fabrics behind her, ancient Greece"],
  ["villager_innkeeper_portrait", "a jolly grey haired innkeeper with a grey beard and a red tunic, wooden tavern with barrels behind him, ancient Greece"],
  ["villager_elder_portrait", "a wise old man with a long white beard and a beige robe, storyteller, starry sky and temple columns behind him, ancient Greece"],
  ["villager_priestess_portrait", "a serene priestess of Athena with long brown hair, white robe and golden ornaments, sacred flame of a marble temple behind her"],
  ["villager_boy_portrait", "a cheerful village boy with messy brown hair and a green tunic, excited expression, Greek village behind him"],
  ["villager_girl_portrait", "a lively village girl with long blond hair and a pink dress, playful smile, Greek village with white houses behind her"],
];
// Background of the title screen (4.17), wide.
jobs.push({
  name: "title_background",
  prompt: `The Sanctuary of Athena at night seen from afar: a rocky mountain with twelve Greek marble temples linked by long stairs, a giant statue of Athena on the summit, a starry sky full of glowing constellations, the warm lights of a small Greek village at the foot, , wide landscape background art, no characters, no text`,
  fallback: `A mountain with twelve Greek marble temples linked by long stairs and a giant goddess statue on top, at night under a starry sky with glowing constellations, a small Greek village with warm lights at the foot, 1980s anime background art, wide landscape, no text`,
  quality: "high",
  size: "1536x1024",
});

for (const [name, who] of npcPortraits) {
  jobs.push({
    name,
    prompt: `Bust portrait of ${who}, ${STYLE}, square composition, no text`,
    fallback: `Bust portrait of ${who}, 1980s anime cel-shaded style, square composition, no text`,
    quality: "medium",
  });
}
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

async function generate(prompt, quality, size = "1024x1024") {
  const res = await fetch("https://api.openai.com/v1/images/generations", {
    method: "POST",
    headers: { "Content-Type": "application/json", Authorization: `Bearer ${KEY}` },
    body: JSON.stringify({ model: MODEL, prompt, size, quality, n: 1 }),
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
    await writeFile(file, await generate(job.prompt, job.quality, job.size));
    return `ok ${job.name}`;
  } catch (e) {
    try {
      await writeFile(file, await generate(job.fallback, job.quality, job.size));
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
