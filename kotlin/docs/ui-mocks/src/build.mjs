// Builds the self-contained mock pages: fonts, art, CSS and script inlined, no network requests.
// Run from the repository root: node kotlin/docs/ui-mocks/src/build.mjs
import { readFileSync, writeFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const src = dirname(fileURLToPath(import.meta.url));
const out = join(src, "..");
const root = join(out, "../../..");
const b64 = (p) => readFileSync(join(root, p)).toString("base64");

const FONTS = [
  ["Bookinsanity", "bookinsanity.otf", "normal", "normal"],
  ["Bookinsanity", "bookinsanity-italic.otf", "normal", "italic"],
  ["Bookinsanity", "bookinsanity-bold.otf", "bold", "normal"],
  ["Mr Eaves Small Caps", "mr-eaves-small-caps.otf", "normal", "normal"],
  ["Nodesto Caps Condensed", "nodesto-caps-condensed.otf", "normal", "normal"],
  ["Scaly Sans", "scaly-sans.otf", "normal", "normal"],
  ["Scaly Sans", "scaly-sans-bold.otf", "bold", "normal"],
  ["Scaly Sans Caps", "scaly-sans-caps.otf", "normal", "normal"],
];
const ART = {
  road: "plugins/adventures/goblin-ambush/assets/road.webp",
  map: "plugins/adventures/goblin-ambush/assets/road-map.webp",
  gw: "plugins/adventures/goblin-ambush/assets/goblin-warrior.webp",
  gc: "plugins/adventures/goblin-ambush/assets/goblin-chief.webp",
  camp: "plugins/adventures/goblin-ambush/assets/camp.webp",
};

const fontCss = FONTS.map(
  ([family, file, weight, style]) =>
    `@font-face{font-family:"${family}";src:url(data:font/otf;base64,${b64(`app/desktop/fonts/${file}`)}) format("opentype");font-weight:${weight};font-style:${style}}`,
).join("\n");
const artCss = `:root{${Object.entries(ART)
  .map(([k, p]) => `--art-${k}:url(data:image/webp;base64,${b64(p)})`)
  .join(";")}}`;
const css = ["mock.css", "gallery.css"].map((f) => readFileSync(join(src, f), "utf8")).join("\n");
const js = ["mock.js", "pages.js", "more.js", "motion.js", "index.js"]
  .map((f) => {
    return readFileSync(join(src, f), "utf8");
  })
  .join("\n");

const pages = process.argv.slice(2).length ? process.argv.slice(2) : ["d7", "d13", "d10", "d6", "d9", "index"];
for (const pid of pages) {
  const html = `<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Re-roll UI mocks · ${pid === "index" ? "gallery" : `decision ${pid.slice(1)}`}</title>
<style>
${fontCss}
${artCss}
${css}
</style>
</head>
<body>
<div id="app"></div>
<script>
${js}
boot(${JSON.stringify(pid)});
</script>
</body>
</html>
`;
  writeFileSync(join(out, `${pid}.html`), html);
  console.log(`${pid}.html ${(html.length / 1024).toFixed(0)} KB`);
}
