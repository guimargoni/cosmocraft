// Rebalances the base damage of the techniques from what the GameTests measured (tools/out/st_now.txt, one line
// per armor: "<armor>: <technique>=<damage> ..."), so each role hits the same in every cloth of a tier:
//   slot 1 (basic): damage per second of cooldown; slot 5 (ultimate): damage per use; a few mid techniques capped.
// Writes the new defaults into TechniqueStats.java and into run/config/cosmocraft-server.toml.
// Usage (project root): node tools/balance-techniques.mjs
import fs from "node:fs";

const STATS = "src/main/java/com/cosmocraft/technique/TechniqueStats.java";
const TOML = "run/config/cosmocraft-server.toml";
const TIER = { bronze: ["pegasus", "dragon", "cygnus", "andromeda", "phoenix"], silver: ["lizard", "eagle", "crow"] };
const tierOf = (armor) => (TIER.bronze.includes(armor) ? "bronze" : TIER.silver.includes(armor) ? "silver" : "gold");
const BASIC_DPS = { bronze: 18, silver: 22.5, gold: 27 };
const ULTIMATE = { bronze: 110, silver: 137, gold: 165 };
// not pure damage (buffs, control, special rules): left as they are
const SKIP = new Set(["pegasus_burning_cosmo", "phoenix_rebirth", "virgo_treasure_of_heaven", "cancer_underworld_waves",
  "gemini_demon_emperor_fist", "libra_twin_swords"]);
// mid techniques far above the others: damage per use capped
const MID_CAP = { leo_lightning_plasma: 72, sagittarius_atomic_thunderbolt: 67, scorpio_fourteen_needles: 72, pisces_piranha_rose: 64 };

let src = fs.readFileSync(STATS, "utf8");
const stats = {};
for (const m of src.matchAll(/put\("([a-z_]+)", ([\d.]+), ([\d.]+), ([\d.]+)\);/g)) stats[m[1]] = { cost: +m[2], cd: +m[3], dmg: +m[4] };

const changes = {};
for (const line of fs.readFileSync("tools/out/st_now.txt", "utf8").split("\n")) {
  const i = line.indexOf(": ");
  if (i < 0) continue;
  const armor = line.slice(0, i);
  const ids = line.slice(i + 2).split(" ").map((p) => p.split("=")).filter((p) => p[1]);
  ids.forEach(([id, v], slot) => {
    const measured = parseFloat(v.replace(",", "."));
    const s = stats[id];
    if (!s || SKIP.has(id) || measured < 5) return;
    let target = null;
    if (slot === 0) target = BASIC_DPS[tierOf(armor)] * s.cd;
    else if (slot === 4) target = ULTIMATE[tierOf(armor)];
    else if (MID_CAP[id] && measured > MID_CAP[id]) target = MID_CAP[id];
    if (target === null) return;
    const factor = target / measured;
    if (Math.abs(factor - 1) < 0.1) return;
    const dmg = Math.round(s.dmg * factor * 100) / 100;
    changes[id] = { from: s.dmg, to: dmg, measured, target: Math.round(target) };
  });
}

for (const [id, c] of Object.entries(changes)) {
  const s = stats[id];
  src = src.replace(`put("${id}", ${fmt(s.cost)}, ${fmt(s.cd)}, ${fmt(s.dmg)});`, `put("${id}", ${fmt(s.cost)}, ${fmt(s.cd)}, ${fmt(c.to)});`);
}
fs.writeFileSync(STATS, src);

if (fs.existsSync(TOML)) {
  let t = fs.readFileSync(TOML, "utf8");
  for (const [id, c] of Object.entries(changes)) {
    const at = t.indexOf(`[techniques.${id}]`);
    if (at < 0) continue;
    const d = t.indexOf("damage =", at);
    const end = t.indexOf("\n", d);
    t = t.slice(0, d) + `damage = ${c.to}` + t.slice(end);
  }
  fs.writeFileSync(TOML, t);
}
for (const [id, c] of Object.entries(changes)) console.log(`${id.padEnd(34)} ${c.from} -> ${c.to}   (measured ${c.measured}, target ${c.target})`);

function fmt(n) {
  // the numbers as they are written in TechniqueStats (integers without ".0")
  return Number.isInteger(n) ? String(n) : String(n);
}
