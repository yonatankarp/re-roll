/* Re-roll UI mocks: every screen is a function that returns HTML. The pages and the PNG renders share them. */
"use strict";

/* ---------------- Content: shipped names, plus marked placeholders ---------------- */

const HERO = { name: "Dara Wynn", short: "Dara", hp: 10, max: 10, ac: 16, line: "Human Cleric 1 · Acolyte" };

const STORY = {
  adventure: "Ambush on the Old Road",
  title: "The Old Road",
  art: "road",
  // The first line is the shipped scene's; the rest is placeholder prose written for these mocks.
  paras: [
    "Two dead horses block the trail, and the crows have not touched them. Their packs have been slit open and emptied. The mud around them is churned with small, bare footprints that lead off the road and into the pines on your left. Somewhere among the trunks a branch creaks, then goes still.",
    "Sera nocks an arrow without a word. Tobin crouches by the nearer horse, touches the broken shaft in its flank and looks up at you, waiting to hear what you want to do.",
  ],
  choices: [
    { t: "Check the treeline", s: "<em>Perception</em> check · DC 12 · you are trained (+5)" },
    { t: "Search the saddlebags", s: "<em>Investigation</em> check · DC 10 · −1" },
    { t: "Call out to whoever is hiding", s: "They will know where you stand" },
    { t: "Turn back and warn the village", s: "Ends the adventure here", ends: true },
  ],
};

const FIGHT = {
  title: "Ambush",
  text: "Arrows hiss out of the pines as more goblins rush the road.",
  round: 1,
  log: [
    ["Goblin Warrior 2 shoots Sera: ", "17 against AC 15, a hit.", "hit", " Sera takes 4 piercing damage."],
    ["Sera shoots Goblin Warrior 1: ", "11 against AC 15, a miss.", "miss", ""],
  ],
};

const PARTY = [
  { id: "D", name: "Dara Wynn", hp: 10, max: 10, now: true },
  { id: "S", name: "Sera", hp: 8, max: 12 },
  { id: "T", name: "Tobin", hp: 11, max: 11 },
  { id: "I", name: "Ivy", hp: 9, max: 9 },
];

// Squares on the shipped road map (16 by 11).
const TOKENS = [
  { id: "D", x: 3, y: 5, now: true },
  { id: "S", x: 2, y: 4 },
  { id: "T", x: 2, y: 6 },
  { id: "I", x: 1, y: 5 },
  { foe: "gw", n: 1, x: 7, y: 4 },
  { foe: "gw", n: 2, x: 8, y: 6 },
  { foe: "gc", x: 10, y: 5 },
];

const ORDER = [
  { id: "I", name: "Ivy", done: true },
  { foe: "gw", name: "Goblin 2", done: true },
  { id: "S", name: "Sera", done: true },
  { id: "D", name: "Dara", now: true },
  { foe: "gw", name: "Goblin 1" },
  { id: "T", name: "Tobin" },
  { foe: "gc", name: "Chief" },
];

// Dara's turn: 2024 cleric numbers from the pregen (WIS 17, proficiency +2, scale mail and shield).
const ACTIONS = {
  attacks: [
    { t: "Guiding Bolt", s: "Goblin Warrior 1 · +5 to hit · 4d6 radiant", c: "1st-level slot<br>2 left", icon: "bolt" },
    { t: "Sacred Flame", s: "Goblin Warrior 1 · DEX save, DC 13 · 1d8 radiant", c: "cantrip", icon: "flame" },
    { t: "Mace", s: "walk 15 ft first · +3 to hit · 1d6+1", c: "weapon", icon: "mace" },
  ],
  actions: [
    { t: "Dash", s: "+30 ft this turn", icon: "boot" },
    { t: "Dodge", s: "attacks on you have Disadvantage", icon: "shield" },
    { t: "Disengage", s: "no Opportunity Attacks", icon: "step" },
    { t: "Help", s: "give an ally Advantage", icon: "hand" },
    { t: "Hide", s: "Stealth check, DC 15", icon: "eye" },
    { t: "Cure Wounds", s: "touch · 2d8+3", icon: "heart" },
  ],
  bonus: [{ t: "Healing Word", s: "Sera · 60 ft · 2d4+3", c: "bonus action<br>1st-level slot", icon: "word" }],
};

/* ---------------- Icons (drawn for the mocks) ---------------- */

const IC = {
  journal: '<path d="M5 4h11a3 3 0 0 1 3 3v13H8a3 3 0 0 1-3-3z"/><path d="M5 17a3 3 0 0 1 3-3h11"/><path d="M9 8h6"/>',
  menu: '<path d="M4 7h16M4 12h16M4 17h16"/>',
  sheet: '<circle cx="12" cy="8" r="3.5"/><path d="M5 20c1-4 4-6 7-6s6 2 7 6"/>',
  expand: '<path d="M4 10V4h6M20 14v6h-6M4 4l6 6M20 20l-6-6"/>',
  back: '<path d="M15 5l-7 7 7 7"/>',
  save: '<path d="M5 4h11l3 3v13H5z"/><path d="M8 4v5h7V4M8 20v-6h8v6"/>',
  close: '<path d="M6 6l12 12M18 6L6 18"/>',
  bolt: '<path d="M13 2L5 14h6l-1 8 8-12h-6z"/>',
  flame: '<path d="M12 3c1 4 6 6 6 11a6 6 0 0 1-12 0c0-3 2-4 2-7 2 1 3 3 3 5 1-2 1-6 1-9z"/>',
  mace: '<path d="M4 20l9-9"/><circle cx="15.5" cy="8.5" r="4"/><path d="M15.5 2.5v2M21.5 8.5h-2M15.5 14.5v-2M9.5 8.5h2"/>',
  boot: '<path d="M8 3h5v9l6 3v4H6l1-8z"/><path d="M6 19h13"/>',
  shield: '<path d="M12 3l7 3v5c0 5-3 8-7 10-4-2-7-5-7-10V6z"/>',
  step: '<path d="M4 12h12M12 6l6 6-6 6"/><path d="M4 6v12"/>',
  hand: '<path d="M7 12V6a1.5 1.5 0 0 1 3 0v5V4a1.5 1.5 0 0 1 3 0v7V5a1.5 1.5 0 0 1 3 0v8l1-2a1.5 1.5 0 0 1 2.6 1.5L16 19a4 4 0 0 1-3.5 2H11a4 4 0 0 1-4-4z"/>',
  eye: '<path d="M2 12s4-7 10-7 10 7 10 7-4 7-10 7S2 12 2 12z"/><path d="M4 20L20 4"/>',
  heart: '<path d="M12 20s-8-5-8-11a4.5 4.5 0 0 1 8-2.5A4.5 4.5 0 0 1 20 9c0 6-8 11-8 11z"/><path d="M12 9v6M9 12h6"/>',
  word: '<path d="M4 5h16v10H9l-5 4z"/><path d="M12 7v6M9 10h6"/>',
  end: '<path d="M6 4v16M10 6h9l-3 4 3 4h-9"/>',
  more: '<circle cx="5" cy="12" r="1.5"/><circle cx="12" cy="12" r="1.5"/><circle cx="19" cy="12" r="1.5"/>',
  sword: '<path d="M14 4h6v6L9 21l-3-3 3-3-3-3 3 3z"/><path d="M5 19l-1 1"/>',
  rest: '<path d="M5 20l7-14 7 14M8 20l4-6 4 6"/>',
};
const ic = (name, size = 22) =>
  `<svg class="ic" viewBox="0 0 24 24" style="width:${size}px;height:${size}px">${IC[name]}</svg>`;

/* ---------------- Pieces ---------------- */

function bar(device, opts = {}) {
  if (typeof device === "object") device = undefined;
  const hp = `<span class="stat">HP</span><span class="num">${HERO.hp}/${HERO.max}</span><span class="hpbar"><i style="width:100%"></i></span>`;
  if (device === "phone") {
    return `<header class="bar phone">
      <span class="logo">Re-roll</span>
      <span class="chip">${hp}<span class="stat">AC</span><span class="num">${HERO.ac}</span></span>
      ${opts.noJournal ? "" : `<span class="btn" aria-label="Journal">${ic("journal", 24)}</span>`}
      <span class="btn" aria-label="Menu">${ic("menu", 24)}</span>
    </header>`;
  }
  return `<header class="bar">
    <span class="logo">Re-roll</span>
    ${opts.saved ? `<span style="font:14px var(--font-caps);color:var(--gold)">✓ Saved</span>` : ""}
    <span class="chip"><span class="who">${HERO.name}</span>${hp}<span class="stat">AC</span><span class="num">${HERO.ac}</span></span>
    ${opts.noJournal ? "" : `<span class="btn">${ic("journal", 20)} Journal</span>`}
    <span class="btn">${ic("sheet", 20)} Sheet</span>
    <span class="btn">${ic("menu", 20)} Menu</span>
  </header>`;
}

const art = (name) => `background-image:var(--art-${name})`;

function narration(paras, cls = "") {
  return `<div class="narr ${cls}">${paras.map((p) => `<p>${p}</p>`).join("")}</div>`;
}

function choice(c, i, cls = "") {
  return `<div class="choice ${c.ends ? "ends" : ""} ${cls}"><span class="n">${i + 1}</span><span class="t"><b>${c.t}</b>${
    c.s ? `<span>${c.s}</span>` : ""
  }</span></div>`;
}
function choices(list, opts = {}) {
  return `<div class="choices" style="${opts.style || ""}">${list
    .map((c, i) => choice(c, i, i === opts.focus ? "focus" : ""))
    .join("")}</div>`;
}

function ornament() {
  return `<svg viewBox="0 0 200 14" style="width:160px;height:12px;display:block;margin:6px auto 12px"><path d="M0 7h80M120 7h80" stroke="#c9ad6a" stroke-width="1.5"/><path d="M100 1l6 6-6 6-6-6z" fill="#922610"/><circle cx="86" cy="7" r="2" fill="#c9ad6a"/><circle cx="114" cy="7" r="2" fill="#c9ad6a"/></svg>`;
}

function token(t, x0, y0, sq) {
  const size = Math.round(sq * 0.78);
  const off = Math.round((sq - size) / 2);
  const left = (t.x - x0) * sq + off;
  const top = (t.y - y0) * sq + off;
  const style = `left:${left}px;top:${top}px;width:${size}px;height:${size}px;font-size:${Math.round(size * 0.36)}px`;
  if (t.foe) {
    return `<div class="token foe ${t.cls || ""}" style="${style};${art(t.foe)}">${
      t.n ? `<span class="hp" style="font-size:10px">${t.n}</span>` : ""
    }</div>`;
  }
  return `<div class="token ${t.now ? "now" : ""} ${t.cls || ""}" style="${style}">${t.id}</div>`;
}

function sqDiv(cls, x, y, x0, y0, sq, extra = "") {
  return `<div class="sq ${cls}" style="left:${(x - x0) * sq}px;top:${(y - y0) * sq}px;width:${sq}px;height:${sq}px;${extra}"></div>`;
}

// Every square Dara can reach with 30 ft (6 squares), not through tokens, inside the map.
function reachable(from, steps, blocked) {
  const out = [];
  for (let x = 0; x < 16; x += 1) {
    for (let y = 0; y < 11; y += 1) {
      const d = Math.max(Math.abs(x - from.x), Math.abs(y - from.y));
      if (d > 0 && d <= steps && !blocked.some((b) => b.x === x && b.y === y)) out.push({ x, y });
    }
  }
  return out;
}
function around(t) {
  const out = [];
  for (let dx = -1; dx <= 1; dx += 1) for (let dy = -1; dy <= 1; dy += 1) if (dx || dy) out.push({ x: t.x + dx, y: t.y + dy });
  return out;
}

function map(o) {
  const { x0, y0, cols, rows, sq } = o;
  const tokens = o.tokens || TOKENS;
  const inView = (p) => p.x >= x0 && p.x < x0 + cols && p.y >= y0 && p.y < y0 + rows;
  let layers = "";
  (o.lit || []).filter(inView).forEach((p) => (layers += sqDiv("lit", p.x, p.y, x0, y0, sq)));
  (o.reach || []).filter(inView).forEach((p) => (layers += sqDiv("reach", p.x, p.y, x0, y0, sq)));
  if (o.dest) layers += sqDiv("dest", o.dest.x, o.dest.y, x0, y0, sq);
  let svg = "";
  if (o.path) {
    const pts = o.path.map((p) => `${(p.x - x0 + 0.5) * sq},${(p.y - y0 + 0.5) * sq}`).join(" ");
    svg += `<polyline points="${pts}" fill="none" stroke="#2c5e3a" stroke-width="${sq * 0.12}" stroke-dasharray="${sq * 0.05} ${sq * 0.22}" stroke-linecap="round"/>`;
    o.path.slice(1, -1).forEach((p) => {
      svg += `<circle cx="${(p.x - x0 + 0.5) * sq}" cy="${(p.y - y0 + 0.5) * sq}" r="${sq * 0.09}" fill="#2c5e3a"/>`;
    });
  }
  if (o.aim) {
    const a = o.aim;
    svg += `<line x1="${(a.from.x - x0 + 0.5) * sq}" y1="${(a.from.y - y0 + 0.5) * sq}" x2="${(a.to.x - x0 + 0.5) * sq}" y2="${(a.to.y - y0 + 0.5) * sq}" stroke="#e69a28" stroke-width="3" stroke-dasharray="8 6"/>
      <circle cx="${(a.to.x - x0 + 0.5) * sq}" cy="${(a.to.y - y0 + 0.5) * sq}" r="${sq * 0.52}" fill="none" stroke="#e69a28" stroke-width="3"/>`;
  }
  const toks = tokens.filter(inView).map((t) => token(t, x0, y0, sq)).join("");
  const off = tokens.filter((t) => !inView(t) && t.foe);
  const offs = off.length && o.offTag !== false
    ? `<div class="offmap" style="top:${(off[0].y - y0 + 0.2) * sq}px">${off.length} foe${off.length > 1 ? "s" : ""} →</div>`
    : "";
  const tools = o.tools === false ? "" : `<div class="map-tools"><span>−</span><span>+</span></div>`;
  const hint = o.hint ? `<div class="map-hint">${o.hint}</div>` : "";
  return `<div class="map" style="width:${cols * sq + 6}px;height:${rows * sq + 6}px;${art("map")};background-size:${16 * sq}px ${11 * sq}px;background-position:${-x0 * sq}px ${-y0 * sq}px;${o.style || ""}">
    <div style="position:absolute;inset:0;overflow:hidden">${layers}<svg class="over" width="${cols * sq}" height="${rows * sq}">${svg}</svg>${toks}${o.extra || ""}</div>${offs}${hint}${tools}</div>`;
}

function order(list = ORDER) {
  return `<div class="order">${list
    .map(
      (o) =>
        `<span class="o ${o.foe ? "foe" : ""} ${o.now ? "now" : ""} ${o.done ? "done" : ""}"><i style="${
          o.foe ? art(o.foe) : ""
        }">${o.foe ? "" : o.id}</i>${o.name}</span>`,
    )
    .join("")}</div>`;
}

function party(cols = 4) {
  return `<div class="party" style="grid-template-columns:repeat(${cols},1fr)">${PARTY.map(
    (p) =>
      `<div class="pm ${p.now ? "now" : ""}"><span class="face">${p.id}</span><span><b>${p.name}</b>${p.hp}/${p.max} HP<span class="hpbar ${
        p.hp < p.max ? "hurt" : ""
      }"><i style="width:${(100 * p.hp) / p.max}%"></i></span></span></div>`,
  ).join("")}</div>`;
}

function econ(opts = {}) {
  return `<div class="econ"><span class="move">${opts.move || "30 ft to move"}</span><span class="${opts.actionUsed ? "used" : ""}">Action</span><span class="${
    opts.bonusUsed ? "used" : ""
  }">Bonus action</span><span>Reaction</span></div>`;
}

function logNote(title = "What just happened") {
  return `<div class="note"><h4>${title}</h4>${FIGHT.log
    .map((l) => `<p>${l[0]}<span class="${l[2]}">${l[1]}</span>${l[3]}</p>`)
    .join("")}</div>`;
}

function act(a, n, cls = "") {
  return `<div class="act ${cls}">${n === null ? "" : `<span class="n">${n}</span>`}<span class="t"><b>${a.t}</b>${
    a.s ? `<span>${a.s}</span>` : ""
  }</span>${a.c ? `<span class="cost">${a.c}</span>` : ""}</div>`;
}

// The full list, numbered: decision 13 B. `short` drops the second line of the plain actions.
function actionList(opts = {}) {
  let n = 0;
  const num = () => (opts.numbers === false ? null : (n = (n + 1) % 10));
  const shortActs = ACTIONS.actions.map((a) => ({ t: a.t, s: opts.short ? "" : a.s }));
  const h = (t, s = "") => `<div class="h-sec" style="margin:${opts.tight ? "10px 0 5px" : ""}">${t}<small>${s}</small></div>`;
  return `${h("Attacks and spells", "uses your action")}
    <div class="acts">${ACTIONS.attacks.map((a, i) => act(a, num(), i === opts.sel ? "sel" : "")).join("")}</div>
    ${h("Other actions")}
    <div class="acts grid2" style="${opts.grid3 ? "grid-template-columns:1fr 1fr 1fr" : ""}">${shortActs.map((a) => act(a, num())).join("")}</div>
    ${h("Bonus action")}
    <div class="acts">${ACTIONS.bonus.map((a) => act(a, num())).join("")}</div>`;
}

function endTurn(kbd = true) {
  return `<div class="end-turn">${ic("end", 20)} End your turn ${kbd ? '<span class="kbd">E</span>' : ""}</div>`;
}

/* ---------------- Screens: the game screen (decision 7) ---------------- */

const DESK = { w: 1280, h: 800 };
const PHONE = { w: 400, h: 860 };
const TABLET = { w: 800, h: 1100 };

const FRAMES = {};
function frame(id, size, title, body, cls = "") {
  FRAMES[id] = { id, w: size.w, h: size.h, title, cls, body };
}

// --- A: a single column ---
frame("d7-A-story-desktop", DESK, "A · story · desktop", () => `${bar()}
  <main style="width:760px;margin:0 auto;padding:18px 0 0;flex:1;min-height:0;position:relative">
    <div class="plate" style="height:190px;${art(STORY.art)};background-position:center 35%"></div>
    <h1 class="scene-title" style="margin-top:20px">${STORY.title}</h1>
    <p class="scene-sub">${STORY.adventure} · you play ${HERO.name}, a Human Cleric</p>
    ${narration(STORY.paras)}
    ${choices(STORY.choices, { style: "margin-top:4px" })}
  </main>`);

frame("d7-A-story-phone", PHONE, "A · story · phone", () => `${bar("phone")}
  <main style="flex:1;min-height:0;position:relative;overflow:hidden;padding:0 16px">
    <div class="plate" style="height:140px;margin:14px 0 0;${art(STORY.art)};background-position:center 35%"></div>
    <h1 class="scene-title" style="margin-top:16px;font-size:26px">${STORY.title}</h1>
    <p class="scene-sub">${STORY.adventure}</p>
    ${narration(STORY.paras, "small")}
    ${choices(STORY.choices)}
    <div class="scroll-fade"></div>
  </main>`);

frame("d7-A-fight-desktop", DESK, "A · fight · desktop", () => `${bar()}
  <main style="flex:1;min-height:0;padding:16px 26px;display:flex;flex-direction:column">
    <h1 class="scene-title" style="font-size:26px">${FIGHT.title}<span class="muted" style="font:italic 16px var(--font-body);margin-left:14px">${FIGHT.text}</span></h1>
    <div style="display:flex;gap:26px;flex:1;min-height:0;margin-top:12px">
      <div style="display:flex;flex-direction:column;gap:10px">
        ${map({ x0: 0, y0: 1, cols: 12, rows: 9, sq: 52 })}
        ${order()}
      </div>
      <div style="flex:1;min-width:0;display:flex;flex-direction:column">
        <h2 class="turn-h">Round 1 · your turn</h2>
        <p class="turn-sub">${HERO.name}, ${HERO.hp}/${HERO.max} HP</p>
        ${econ()}
        <div style="margin-top:10px">${logNote()}</div>
        ${actionList({ short: true, tight: true, grid3: true })}
        <div style="height:10px"></div>${endTurn()}
      </div>
    </div>
  </main>`);

frame("d7-A-fight-phone", PHONE, "A · fight · phone", () => `${bar("phone")}
  <main style="flex:1;min-height:0;position:relative;overflow:hidden;padding:12px 8px 0">
    <h1 class="scene-title" style="font-size:22px">${FIGHT.title}</h1>
    <p class="scene-sub" style="font-size:14px;margin-bottom:10px">${FIGHT.text}</p>
    ${map({ x0: 0, y0: 2, cols: 8, rows: 7, sq: 47.5 })}
    <div style="padding:12px 6px 0">
      <h2 class="turn-h" style="font-size:22px">Round 1 · your turn</h2>
      <div style="margin:8px 0">${econ()}</div>
      ${logNote()}
      ${actionList({ short: true, tight: true })}
    </div>
    <div class="scroll-fade"></div>
  </main>`);

// --- B: an open book ---
frame("d7-B-story-desktop", DESK, "B · story · desktop", () => `${bar()}
  <div class="book">
    <section class="page left">
      <div class="plate" style="flex:1;${art(STORY.art)};background-position:center 40%"></div>
      <p class="plate-cap">The Old Road, at the edge of the pines</p>
      <span class="folio">${STORY.adventure}</span>
    </section>
    <section class="page right">
      <h1 class="scene-title">${STORY.title}</h1>
      <p class="scene-sub">You play ${HERO.name}, a Human Cleric</p>
      ${narration(STORY.paras)}
      ${ornament()}
      ${choices(STORY.choices)}
      <span class="folio">Scene 1</span>
    </section>
  </div>`, "desk");

frame("d7-B-story-phone", PHONE, "B · story · phone", () => `${bar("phone")}
  <div class="plate" style="flex:none;height:150px;margin:0;border:0;box-shadow:inset 0 -12px 18px rgb(0 0 0 / 25%);${art(STORY.art)};background-position:center 35%">
    <span class="enlarge" style="color:#f3e7c9">${ic("expand", 20)}</span>
  </div>
  <main style="flex:1;min-height:0;position:relative;overflow:hidden;padding:14px 18px 0">
    <h1 class="scene-title" style="font-size:26px">${STORY.title}</h1>
    <p class="scene-sub" style="margin-bottom:10px">${STORY.adventure}</p>
    ${narration(STORY.paras, "small")}
    <div class="scroll-fade"></div>
  </main>
  <div class="pin">${choices(STORY.choices)}</div>`);

frame("d7-B-fight-desktop", DESK, "B · fight · desktop", () => `${bar()}
  <div class="book">
    <section class="page left" style="padding:20px 22px 20px">
      <h1 class="scene-title" style="font-size:24px">${FIGHT.title}</h1>
      <p class="scene-sub" style="margin-bottom:10px">${FIGHT.text}</p>
      ${map({ x0: 0, y0: 1, cols: 12, rows: 9, sq: 46.5, hint: "Tap a square to move, a foe to attack" })}
      <div class="h-sec" style="margin-top:12px">Turn order<small>round 1</small></div>
      ${order()}
      <div class="h-sec" style="margin-top:10px">The party</div>
      ${party()}
    </section>
    <section class="page right" style="padding:20px 30px 20px">
      <h2 class="turn-h">Your turn, ${HERO.short}</h2>
      <div style="margin:8px 0 10px">${econ()}</div>
      ${logNote()}
      ${actionList({ short: true, tight: true, grid3: true })}
      <div style="height:12px"></div>${endTurn()}
    </section>
  </div>`, "desk");

frame("d7-B-fight-phone", PHONE, "B · fight · phone", () => `${bar("phone")}
  <div style="flex:none;padding:6px 14px;background:#e4d5b2;border-bottom:1px solid var(--line);font:15px/1.3 var(--font-ui);display:flex;justify-content:space-between"><b style="font:17px var(--font-head);color:var(--accent)">${FIGHT.title} · round 1</b><span class="muted">2 foes in sight</span></div>
  <main style="flex:1;position:relative;overflow:hidden;background:#d8c9a2">
    ${map({ x0: 1, y0: 1, cols: 8, rows: 9, sq: 49.25, style: "border-width:0 0 3px;border-radius:0", tools: false })}
    <div class="map-tools" style="position:absolute;right:8px;top:8px;bottom:auto"><span>−</span><span>+</span></div>
    <div class="sheet" style="height:384px">
      <div class="grab"></div>
      <div class="body">
        <h2 class="turn-h" style="font-size:23px">Your turn, ${HERO.short}</h2>
        <div style="margin:8px 0 2px">${econ({ move: "30 ft" })}</div>
        <div class="h-sec" style="margin:10px 0 6px">Attacks and spells<small>your action</small></div>
        <div class="acts">${ACTIONS.attacks.map((a) => act(a, null)).join("")}</div>
        <div class="h-sec" style="margin:10px 0 6px">Other actions</div>
        <div class="acts grid2">${ACTIONS.actions.slice(0, 2).map((a) => act({ t: a.t }, null)).join("")}</div>
        <div class="scroll-fade"></div>
      </div>
    </div>
  </main>`);

// --- C: a stage with a dock ---
frame("d7-C-story-desktop", DESK, "C · story · desktop", () => `${bar()}
  <div style="flex:none;height:446px;position:relative;${art(STORY.art)};background-size:cover;background-position:center 38%">
    <div style="position:absolute;inset:0;background:linear-gradient(180deg,transparent 55%,rgb(20 14 8 / 75%))"></div>
    <h1 style="position:absolute;left:36px;bottom:16px;margin:0;font:46px/1 var(--font-title);color:#f6ecd5;text-shadow:0 2px 8px #000">${STORY.title}</h1>
  </div>
  <div style="flex:1;min-height:0;display:grid;grid-template-columns:1fr 520px;gap:26px;padding:16px 30px 16px;border-top:3px solid var(--gold);position:relative">
    <div style="position:relative;overflow:hidden">${narration(STORY.paras, "small")}</div>
    <div class="choices" style="display:grid;grid-template-columns:1fr 1fr;gap:8px;align-content:start">${STORY.choices
      .map((c, i) => choice({ t: c.t, s: c.s.replace(/ · you are trained \(\+5\)| · −1/, ""), ends: c.ends }, i))
      .join("")}</div>
  </div>`);

frame("d7-C-story-phone", PHONE, "C · story · phone", () => `${bar("phone")}
  <div style="flex:none;height:280px;position:relative;${art(STORY.art)};background-size:cover;background-position:center 35%">
    <div style="position:absolute;inset:0;background:linear-gradient(180deg,transparent 50%,rgb(20 14 8 / 80%))"></div>
    <h1 style="position:absolute;left:18px;bottom:12px;margin:0;font:34px/1 var(--font-title);color:#f6ecd5;text-shadow:0 2px 6px #000">${STORY.title}</h1>
  </div>
  <div style="flex:1;min-height:0;display:flex;flex-direction:column;border-top:3px solid var(--gold)">
    <div style="flex:1;min-height:0;position:relative;overflow:hidden;padding:12px 18px 0">${narration(STORY.paras, "small")}<div class="scroll-fade"></div></div>
    <div style="flex:none;padding:8px 14px 16px">${choices(STORY.choices.map((c) => ({ t: c.t, s: c.s.replace(/ · you are trained \(\+5\)| · −1/, ""), ends: c.ends })))}</div>
  </div>`);

frame("d7-C-fight-desktop", DESK, "C · fight · desktop", () => `${bar()}
  <div style="flex:none;height:470px;position:relative;background:#3a2a1e;display:flex;justify-content:center;align-items:center">
    ${map({ x0: 0, y0: 1, cols: 16, rows: 9, sq: 50, style: "border-width:0 3px;border-radius:0;box-shadow:none" })}
    <div style="position:absolute;left:12px;top:12px;display:flex;flex-direction:column;gap:8px;background:rgb(238 229 206 / 92%);padding:10px;border-radius:8px;width:196px">${party(1)}</div>
    <div style="position:absolute;right:12px;top:12px;width:200px">${order(ORDER).replace('class="order"', 'class="order" style="flex-direction:column;align-items:stretch"')}</div>
  </div>
  <div style="flex:1;min-height:0;display:grid;grid-template-columns:380px 1fr;gap:22px;padding:12px 24px 14px;border-top:3px solid var(--gold)">
    <div>
      <h2 class="turn-h" style="font-size:24px">Your turn, ${HERO.short}</h2>
      <div style="margin:8px 0">${econ()}</div>
      ${logNote().replace('class="note"', 'class="note" style="font-size:13.5px"')}
    </div>
    <div style="display:flex;flex-direction:column;gap:8px">
      <div class="acts" style="display:grid;grid-template-columns:repeat(3,1fr)">${ACTIONS.attacks
        .map((a, i) => act({ t: a.t, s: a.s.split(" · ").slice(1).join(" · ") }, i + 1))
        .join("")}</div>
      <div class="acts" style="display:grid;grid-template-columns:repeat(4,1fr)">${[...ACTIONS.actions.slice(0, 5), ACTIONS.bonus[0]]
        .slice(0, 4)
        .map((a, i) => act({ t: a.t }, i + 4))
        .join("")}</div>
      <div class="acts" style="display:grid;grid-template-columns:repeat(4,1fr)">${[ACTIONS.actions[4], ACTIONS.actions[5], ACTIONS.bonus[0]]
        .map((a, i) => act({ t: a.t }, (i + 8) % 10))
        .join("")}<div class="end-turn" style="margin:0">End turn</div></div>
    </div>
  </div>`);

frame("d7-C-fight-phone", PHONE, "C · fight · phone", () => `${bar("phone")}
  <div style="flex:none;display:flex;gap:4px;padding:5px 8px;background:#3a2a1e">${PARTY.map(
    (p) => `<span style="flex:1;display:flex;align-items:center;gap:5px;font:13px/1.1 var(--font-ui);color:#f3e7c9"><span style="width:26px;height:26px;border-radius:50%;display:grid;place-items:center;font:11px var(--font-caps);background:#2f4766;border:2px solid ${p.now ? "#c9ad6a" : "#5f9b6c"}">${p.id}</span>${p.hp}/${p.max}</span>`,
  ).join("")}</div>
  <div style="flex:none;height:384px;position:relative;overflow:hidden;background:#3a2a1e">
    ${map({ x0: 1, y0: 1, cols: 8, rows: 8, sq: 49.25, style: "border-width:0;border-radius:0;box-shadow:none", tools: false })}
  </div>
  <div style="flex:1;min-height:0;display:flex;flex-direction:column;padding:10px 14px 14px;border-top:3px solid var(--gold);position:relative">
    <div style="display:flex;justify-content:space-between;align-items:center"><h2 class="turn-h" style="font-size:22px">Your turn, ${HERO.short}</h2><div class="tabs"><span class="on">Actions</span><span>Log</span></div></div>
    <div style="margin:8px 0">${econ({ move: "30 ft" })}</div>
    <div class="acts grid2">${[...ACTIONS.attacks, ...ACTIONS.actions.slice(0, 3)]
      .slice(0, 6)
      .map((a) => act({ t: a.t }, null))
      .join("")}</div>
    <div style="display:flex;gap:6px;margin-top:6px"><div class="act" style="flex:1;justify-content:center">${ic("more", 20)} 5 more</div><div class="end-turn" style="flex:1;margin:0">End turn</div></div>
  </div>`);

/* ---------------- Pages ---------------- */

const PAGES = {};

function scaled(f, scale, href) {
  const t = f.t === undefined ? "" : ` data-t="${f.t}"`;
  const live = f.id.startsWith("live-") ? " data-live" : "";
  return `<a class="fr" href="${href}"${t}${live} title="${f.title}: open at full size" style="width:${f.w * scale}px;height:${f.h * scale}px">
    <div class="frame ${f.cls}" style="width:${f.w}px;height:${f.h}px;transform:scale(${scale})">${f.body()}</div></a>`;
}

function renderFrameOnly(id) {
  const f = FRAMES[id];
  document.body.className = "solo";
  document.getElementById("app").innerHTML = `<div class="frame ${f.cls}" id="solo" style="width:${f.w}px;height:${f.h}px">${f.body()}</div>`;
}

function optionHead(o, big) {
  return `<div class="opt-head ${o.rec ? "rec" : ""}"><span class="letter">${o.key}</span><div><h3>${o.name}</h3>${
    o.rec ? '<span class="recmark">Recommended</span>' : ""
  }</div></div>${big ? "" : `<p class="cap">${o.cap}</p>`}`;
}

function renderPage(pid, mode) {
  const p = PAGES[pid];
  const overview = mode === "overview";
  const file = `${pid}.html`;
  const cols = p.options.length;
  // Scale so three desktop frames sit side by side in the content width.
  const width = overview ? 1720 : 1500;
  const colW = Math.floor((width - 40 * (cols - 1)) / cols);
  let rows = "";
  p.rows.forEach((r) => {
    rows += `<h4 class="row-h">${r.label}</h4><div class="row" style="grid-template-columns:repeat(${cols},${colW}px)">`;
    p.options.forEach((o) => {
      const ids = r.frames(o.key);
      rows += `<div class="cell">${ids
        .map((id) => {
          const f = FRAMES[id];
          const s = Math.min(colW / f.w, ((r.maxH || 9999) * (overview ? 1.25 : 1)) / f.h) * (r.scale || 1);
          return `<figure>${scaled(f, s, `${file}?frame=${id}`)}${r.note ? `<figcaption>${r.note(o.key, id)}</figcaption>` : ""}</figure>`;
        })
        .join("")}</div>`;
    });
    rows += "</div>";
  });
  if (p.live && !overview) {
    const live = (dev, s) => `<div class="row" style="grid-template-columns:repeat(${cols},${colW}px)">${p.options
      .map((o) => `<div class="cell"><figure>${scaled(FRAMES[`live-${pid}-${o.key}-${dev}`], s, `${file}?frame=live-${pid}-${o.key}-${dev}`)}</figure></div>`)
      .join("")}</div>`;
    rows = `<h4 class="row-h">Moving: desktop <button id="playpause" class="pp">Pause the motion</button></h4>${live("desktop", colW / 1280)}
      <h4 class="row-h">Moving: phone</h4>${live("phone", 0.7)}${rows}`;
  }
  const heads = `<div class="row heads" style="grid-template-columns:repeat(${cols},${colW}px)">${p.options
    .map((o) => `<div class="cell">${optionHead(o, false)}</div>`)
    .join("")}</div>`;
  document.body.className = overview ? "overview" : "page";
  document.getElementById("app").innerHTML = `<div class="wrap" style="width:${width}px">
    <header class="ph">
      <p class="crumb">${overview ? "Re-roll · Kotlin UI mocks" : '<a href="index.html">Re-roll · Kotlin UI mocks</a>'}</p>
      <h1>${p.title}</h1>
      ${overview ? `<p class="lede">${p.short || p.lede}</p>` : `<p class="lede">${p.lede}</p>`}
    </header>
    ${heads}${rows}
    ${overview ? "" : (p.after || "")}
    ${overview ? `<p class="ocred">Design mocks; the real screens will be drawn in Compose. Fonts by Solbera, CC BY-SA 4.0. Battle map and goblin tokens from game-icons.net (Lorc, Delapouite), CC BY 3.0. Paintings public domain and CC0.</p>` : credits()}
  </div>`;
}

function credits() {
  return `<footer class="credits">
    <p>These are design mocks in HTML and CSS. They show layout and feel; the real screens will be drawn in Compose
    Multiplatform. Click a screen to open it at full size.</p>
    <p>Fonts: Bookinsanity, Mr Eaves Small Caps, Nodesto Caps Condensed, Scaly Sans and Scaly Sans Caps by Solbera,
    CC BY-SA 4.0 (app/desktop/fonts/LICENSE). Battle map: Pine Tree and Dead Wood by Lorc, Stone Pile and Horse Head by
    Delapouite; goblin tokens: Goblin Head by Delapouite and Crown by Lorc; all from game-icons.net, CC BY 3.0, as shipped
    with goblin-ambush. Paintings: Road in a Pine Forest (Ivan Shishkin, 1885), public domain, and Camp Fire (Winslow
    Homer, 1880), CC0, as shipped with goblin-ambush.</p>
    <p>Words: scene titles, the first line of each scene, two of the four story choices and the names come from the shipped
    adventures and the SRD 5.2 rules. The rest of the scene text, two choices and the log lines are placeholders written
    for these mocks.</p>
  </footer>`;
}

function boot(pid) {
  const q = new URLSearchParams(location.search);
  if (q.get("frame")) renderFrameOnly(q.get("frame"));
  else if (pid === "index") renderIndex();
  else renderPage(pid, q.has("overview") ? "overview" : "page");
  if (typeof afterRender === "function") afterRender(q);
}
