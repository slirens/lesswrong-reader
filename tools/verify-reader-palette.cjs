const assert = require("node:assert/strict");
const fs = require("node:fs");
const path = require("node:path");

const main = path.join(__dirname, "..", "app", "src", "main");
const css = fs.readFileSync(path.join(main, "assets", "reading", "tokens_v0316.css"), "utf8");
const activity = fs.readFileSync(path.join(main, "java", "com", "lesswrongreader", "MainActivity.java"), "utf8");
const localPath = activity.match(/!path\.matches\(([^\n]*(?:\n\s*\+ "[^"\n]*")*)\)\) \{/);
assert.ok(localPath, "Read the Reader WebView asset allowlist");
const allowed = new RegExp("^" + [...localPath[1].matchAll(/"(?:\\.|[^"\\])*"/g)]
  .map(([literal]) => JSON.parse(literal)).join("") + "$");
const index = fs.readFileSync(path.join(main, "assets", "index.html"), "utf8");
for (const [, stylesheet] of index.matchAll(/rel="stylesheet" href="([^"]+)"/g)) {
  assert.ok(allowed.test("/" + stylesheet), "Android WebView must load " + stylesheet);
  assert.ok(fs.existsSync(path.join(main, "assets", stylesheet)), "Missing asset " + stylesheet);
}
const cssPalettes = Array.from(css.matchAll(/\{([^}]+)\}/g), match =>
  Object.fromEntries(Array.from(match[1].matchAll(/--reader-([\w-]+):\s*#([0-9a-f]{6})/gi),
    ([, name, hex]) => [name.replaceAll("-", "_"), hex.toUpperCase()])));
assert.equal(cssPalettes.length, 2);

function luminance(hex) {
  const linear = hex.match(/../g).map(component => {
    const srgb = parseInt(component, 16) / 255;
    return srgb <= 0.04045 ? srgb / 12.92 : ((srgb + 0.055) / 1.055) ** 2.4;
  });
  return 0.2126 * linear[0] + 0.7152 * linear[1] + 0.0722 * linear[2];
}

const pairs = [
  ["ink", "paper", 4.5], ["ink", "surface", 4.5], ["ink", "surface_2", 4.5],
  ["ink_muted", "paper", 4.5], ["ink_muted", "surface", 4.5], ["ink_muted", "surface_2", 4.5],
  ["link", "paper", 4.5], ["link", "current", 4.5], ["link", "surface", 4.5],
  ["on_primary", "primary", 4.5], ["primary", "paper", 3],
  ["ink", "current", 4.5], ["link", "surface_2", 3]
];
for (const [index, folder] of ["values", "values-night"].entries()) {
  const xml = fs.readFileSync(path.join(main, "res", folder, "colors_reader.xml"), "utf8");
  const palette = Object.fromEntries(Array.from(xml.matchAll(/name="reader_(\w+)">#([0-9a-f]{6})/gi),
    ([, name, hex]) => [name, hex.toUpperCase()]));
  assert.deepEqual(palette, cssPalettes[index], folder + " XML and CSS tokens must match");
  for (const [fg, bg, minimum] of pairs) {
    const a = luminance(palette[fg]), b = luminance(palette[bg]);
    const ratio = (Math.max(a, b) + 0.05) / (Math.min(a, b) + 0.05);
    assert.ok(ratio >= minimum, folder + " " + fg + "/" + bg + " equals " + ratio.toFixed(2));
    console.log(folder, fg + "/" + bg, ratio.toFixed(2));
  }
}
