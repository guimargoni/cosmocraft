// Merges translation entries into the mod language files, keeping the existing keys.
// Usage: node tools/merge-lang.mjs <entries.json>
// entries.json: { "pt_br": { "key": "texto" }, "en_us": { "key": "text" } }
import { readFileSync, writeFileSync } from "node:fs";

const dir = "src/main/resources/assets/cosmocraft/lang";
const entries = JSON.parse(readFileSync(process.argv[2], "utf8"));
for (const [lang, values] of Object.entries(entries)) {
  const file = `${dir}/${lang}.json`;
  const current = JSON.parse(readFileSync(file, "utf8"));
  const merged = { ...current, ...values };
  writeFileSync(file, JSON.stringify(merged, null, 2) + "\n", "utf8");
  console.log(`${lang}: ${Object.keys(values).length} entries merged, ${Object.keys(merged).length} total`);
}
