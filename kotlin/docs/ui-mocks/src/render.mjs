// Renders every frame of the given pages to png/<frame>.png at 1:1, and each page's overview to <page>-overview.png.
// Uses the installed Google Chrome through the repository's Playwright; fails on any request that leaves the file.
// Run from the repository root: node kotlin/docs/ui-mocks/src/render.mjs d7 [d13 ...]
import { chromium } from "playwright-core";
import { mkdirSync, renameSync } from "node:fs";
import { execFileSync } from "node:child_process";
import { dirname, join } from "node:path";
import { fileURLToPath, pathToFileURL } from "node:url";

const out = join(dirname(fileURLToPath(import.meta.url)), "..");
mkdirSync(join(out, "png"), { recursive: true });
const browser = await chromium.launch({ channel: "chrome" });
const problems = [];
const written = [];

async function open(url, w, h) {
  const page = await browser.newPage({ viewport: { width: w, height: h }, deviceScaleFactor: 1 });
  page.on("request", (r) => {
    if (!/^(file|data):/.test(r.url())) problems.push(`network request: ${r.url()}`);
  });
  page.on("pageerror", (e) => problems.push(`page error: ${e.message}`));
  await page.goto(url);
  await page.evaluate(() => document.fonts.ready);
  return page;
}

// Phone frames: anything to press under 44 px, and anything that overflows sideways.
function audit() {
  const found = [];
  const solo = document.getElementById("solo");
  const box = solo.getBoundingClientRect();
  for (const el of solo.querySelectorAll(".choice,.act,.pbtn,.btn,.end-turn,.tabs span,.map-tools span")) {
    const r = el.getBoundingClientRect();
    const visible = r.bottom > box.top && r.top < box.bottom && r.width > 0 && getComputedStyle(el).visibility !== "hidden";
    if (visible && (r.height < 43.5 || r.width < 43.5) && !el.closest("[data-noaudit]"))
      found.push(`small target ${el.className} "${el.textContent.trim().slice(0, 30)}" ${Math.round(r.width)}x${Math.round(r.height)}`);
  }
  for (const el of solo.querySelectorAll("*")) {
    if (el.scrollWidth > el.clientWidth + 1 && getComputedStyle(el).overflowX === "visible" && el.clientWidth > 0 && !el.closest("[data-noaudit]"))
      found.push(`overflows sideways: ${el.tagName}.${el.className} ${el.scrollWidth}>${el.clientWidth}`);
  }
  return found.slice(0, 12);
}

for (const pid of process.argv.slice(2)) {
  const file = pathToFileURL(join(out, `${pid}.html`)).href;
  const probe = await open(file, 1200, 800);
  const ids = await probe.evaluate((p) => Object.keys(FRAMES).filter((id) => id.startsWith(`${p}-`)), pid);
  const stills = await probe.evaluate((p) => (typeof STILLS === "object" ? STILLS.filter((s) => s.startsWith(`${p}-`)) : []), pid);
  await probe.close();
  for (const spec of [...ids.map((id) => ({ id })), ...stills.map((s) => ({ id: s.split("@")[0], t: s.split("@")[1], name: s.replace("@", "-t") }))]) {
    const size = await (async () => {
      const p = await open(`${file}?frame=${spec.id}`, 400, 400);
      const s = await p.evaluate((id) => ({ w: FRAMES[id].w, h: FRAMES[id].h }), spec.id);
      await p.close();
      return s;
    })();
    const page = await open(`${file}?frame=${spec.id}${spec.t ? `&t=${spec.t}` : ""}`, size.w, size.h);
    await page.waitForTimeout(120);
    if (spec.id.includes("phone") && !spec.id.startsWith("d6-A")) {
      for (const f of await page.evaluate(audit)) problems.push(`${spec.id}: ${f}`);
    }
    const shot = join(out, "png", `${spec.name || spec.id}.png`);
    await page.screenshot({ path: shot });
    written.push(shot);
    await page.close();
  }
  if (pid !== "index") {
    const page = await open(`${file}?overview`, 1800, 1000);
    await page.screenshot({ path: join(out, `${pid}-overview.png`), fullPage: true });
    written.push(join(out, `${pid}-overview.png`));
    await page.close();
  }
  console.log(`${pid}: ${ids.length} frames, ${stills.length} stills`);
}
await browser.close();
// Paintings make full-colour PNGs heavy: a 256-colour palette halves them with no visible loss (needs ffmpeg).
for (const path of written) {
  execFileSync("ffmpeg", ["-loglevel", "error", "-y", "-i", path, "-vf",
    "split[a][b];[a]palettegen=max_colors=256:stats_mode=full[p];[b][p]paletteuse=dither=sierra2_4a", `${path}.q.png`]);
  renameSync(`${path}.q.png`, path);
}
if (problems.length) {
  console.log(problems.join("\n"));
  process.exitCode = 1;
}
