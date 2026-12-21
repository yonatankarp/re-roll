// Mock only: draws the squares the engine reports (data-cells, data-risky as "x,y x,y") and one outline round them.
// The real UI gets these lists from the engine and computes nothing.
for (const zone of document.querySelectorAll("[data-cells]")) {
  const cells = new Set(zone.dataset.cells.trim().split(/\s+/));
  const risky = new Set((zone.dataset.risky ?? "").trim().split(/\s+/));
  // squares inside the region that aren't destinations (the mover's own, an ally's) keep the outline whole
  const holes = new Set((zone.dataset.holes ?? "").trim().split(/\s+/));
  const inside = (c) => cells.has(c) || holes.has(c);
  const [cols, rows] = [16, 11];
  let d = "";
  for (const c of [...cells, ...holes].filter(Boolean)) {
    const [x, y] = c.split(",").map(Number);
    const i = document.createElement("i");
    i.style.cssText = `--x:${x};--y:${y}`;
    if (risky.has(c)) i.className = "risky";
    if (cells.has(c)) zone.append(i);
    // an edge with no reachable neighbour is part of the outline
    if (!inside(`${x},${y - 1}`)) d += `M${x} ${y}H${x + 1}`;
    if (!inside(`${x},${y + 1}`)) d += `M${x} ${y + 1}H${x + 1}`;
    if (!inside(`${x - 1},${y}`)) d += `M${x} ${y}V${y + 1}`;
    if (!inside(`${x + 1},${y}`)) d += `M${x + 1} ${y}V${y + 1}`;
  }
  // the squares out of reach fall into shade, so the reachable ones keep the map's own light and art
  if (zone.classList.contains("reach")) for (let y = 0; y < rows; y++) for (let x = 0; x < cols; x++) {
    if (inside(`${x},${y}`)) continue;
    const o = document.createElement("i");
    o.style.cssText = `--x:${x};--y:${y}`;
    o.className = "out";
    zone.append(o);
  }
  zone.insertAdjacentHTML("beforeend", `<svg viewBox="0 0 ${cols} ${rows}" preserveAspectRatio="none" aria-hidden="true"><path d="${d}"/></svg>`);
}
