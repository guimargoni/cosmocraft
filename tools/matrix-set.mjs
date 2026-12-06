// Sets the state columns of one technique in docs/TECHNIQUE_MATRIX.md.
// Usage: node tools/matrix-set.mjs <id> <state> <change> [evidence] [validation]
import { readFileSync, writeFileSync } from "node:fs";
const [id, state, change, evidence = "código", validation = "técnica"] = process.argv.slice(2);
const file = "docs/TECHNIQUE_MATRIX.md";
const lines = readFileSync(file, "utf8").split("\n");
let found = false;
const out = lines.map(line => {
  const c = line.split("|");
  if (c.length > 9 && c[4].trim() === id) {
    found = true;
    c[5] = ` ${state} `; c[6] = ` ${change.replaceAll("|", "/")} `; c[7] = ` ${evidence} `; c[8] = ` ${validation} `;
    return c.join("|");
  }
  return line;
});
if (!found) throw new Error("unknown technique " + id);
writeFileSync(file, out.join("\n"));
