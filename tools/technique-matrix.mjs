// Lancamento 1: writes docs/TECHNIQUE_MATRIX.md (the 100 techniques in the order of the showcase videos) and keeps
// the columns already filled (state, change, evidence, validation) when run again.
// Usage: node tools/technique-matrix.mjs
import { readFileSync, writeFileSync, existsSync } from "node:fs";
const reg = readFileSync("src/main/java/com/cosmocraft/technique/TechniqueRegistry.java", "utf8");
const ids = [...reg.matchAll(/reg\("([a-z_]+)"/g)].map(m => m[1]);
const pt = JSON.parse(readFileSync("src/main/resources/assets/cosmocraft/lang/pt_br.json", "utf8"));
const order = ["pegasus", "dragon", "cygnus", "andromeda", "phoenix", "lizard", "eagle", "crow", "aries", "taurus", "gemini", "cancer", "leo",
  "virgo", "libra", "scorpio", "sagittarius", "capricorn", "aquarius", "pisces"];
const names = { pegasus: "Pégaso", dragon: "Dragão", cygnus: "Cisne", andromeda: "Andrômeda", phoenix: "Fênix", lizard: "Lagarto", eagle: "Águia",
  crow: "Corvo", aries: "Áries", taurus: "Touro", gemini: "Gêmeos", cancer: "Câncer", leo: "Leão", virgo: "Virgem", libra: "Libra",
  scorpio: "Escorpião", sagittarius: "Sagitário", capricorn: "Capricórnio", aquarius: "Aquário", pisces: "Peixes" };
const file = "docs/TECHNIQUE_MATRIX.md";
const old = {};
if (existsSync(file)) {
  for (const line of readFileSync(file, "utf8").split("\n")) {
    const c = line.split("|").map(s => s.trim());
    if (c.length > 9 && /^[a-z_]+$/.test(c[4])) old[c[4]] = c.slice(5, 9);
  }
}
const rows = [];
let n = 0;
for (const armor of order) {
  const mine = ids.filter(id => id.startsWith(armor + "_"));
  if (mine.length !== 5) throw new Error(`${armor}: ${mine.length} techniques`);
  mine.forEach((id, i) => {
    n++;
    const o = old[id] ?? ["a avaliar", "", "", ""];
    rows.push(`| ${String(n).padStart(3, "0")} | ${names[armor]} | T${i + 1} | ${id} | ${o.join(" | ")} | ${pt["technique.cosmocraft." + id] ?? "?"} |`);
  });
}
if (n !== 100) throw new Error(`${n} techniques`);
writeFileSync(file, `# Matriz das 100 técnicas — Lançamento 1

Gerada por \`node tools/technique-matrix.mjs\` (as colunas de estado são preservadas). Direção artística de cada técnica:
seção 8 da especificação do usuário, resumida em [LANCAMENTO_1_SPEC.md](LANCAMENTO_1_SPEC.md).
Estados: PRESERVAR, REFINAR, REFAZER VISUAL. Validação: "técnica" (build + contratos) e "humana" (vídeo aprovado pelo usuário).

| # | Armadura | Slot | ID | Estado inicial | Alteração | Evidência | Validação | Nome (PT) |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
${rows.join("\n")}
`);
console.log(`${n} techniques written to ${file}`);
