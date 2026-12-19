#!/usr/bin/env node
// Minimal protocol adapter. JavaScript strings use UTF-16, Studio columns count code points.
import { mkdirSync, readFileSync, writeFileSync } from "node:fs";
import { join } from "node:path";

const [source, flag, out] = process.argv.slice(2);
if (!source || flag !== "--out" || !out) {
  console.error("Usage: node main.mjs <source> --out <directory>");
  process.exit(2);
}

const tokens = [];
const errors = [];
const lines = readFileSync(source, "utf8").split(/\r\n?|\n/);
for (const [row, text] of lines.entries()) {
  let column = 0;
  for (const [value] of text.matchAll(/\p{L}+|[0-9]+|\s+|./gu)) {
    const line = row + 1;
    const start = column;
    column += [...value].length;
    if (/\s/u.test(value)) continue;
    const type = /^\p{L}/u.test(value) ? "WORD" : /^[0-9]/.test(value) ? "NUMBER" : null;
    if (type) {
      tokens.push({ type, value, line, col_start: start, col_end: column });
    } else {
      errors.push({ phase: "lexical", message: "Unexpected " + value, line, col: start, col_end: column });
    }
  }
}

mkdirSync(out, { recursive: true });
writeFileSync(join(out, "tokens.json"), JSON.stringify(tokens));
if (errors.length) {
  writeFileSync(join(out, "errors.json"), JSON.stringify(errors));
  process.exitCode = 1;
}
