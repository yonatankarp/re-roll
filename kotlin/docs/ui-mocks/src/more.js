/* Decisions 13, 10 and 6: more screens built from the same pieces. */
"use strict";

/* ---------------- Decision 13: the board and the actions, inside the open book ---------------- */

const GW1 = TOKENS[4];
const PREVIEW = {
  dest: { x: 6, y: 4 },
  path: [{ x: 3, y: 5 }, { x: 4, y: 4 }, { x: 5, y: 4 }, { x: 6, y: 4 }],
  reach: around(GW1),
};

function leftFightPage(mapOpts = {}, below = "") {
  return `<section class="page left" style="padding:20px 22px 20px">
    <h1 class="scene-title" style="font-size:24px">${FIGHT.title}</h1>
    <p class="scene-sub" style="margin-bottom:10px">${FIGHT.text}</p>
    ${map({ x0: 0, y0: 1, cols: 12, rows: 9, sq: 46.5, ...mapOpts })}
    ${below || `<div class="h-sec" style="margin-top:12px">Turn order<small>round 1</small></div>${order()}
    <div class="h-sec" style="margin-top:10px">The party</div>${party()}`}
  </section>`;
}

const ALL_ACTS = [...ACTIONS.attacks, ...ACTIONS.actions.slice(5), ...ACTIONS.bonus, ...ACTIONS.actions.slice(0, 5)];

function iconBar(opts = {}) {
  const items = [...ALL_ACTS.map((a) => ({ t: a.t, icon: a.icon })), { t: "End turn", icon: "end", end: true }];
  return `<div class="ibar" style="${opts.style || ""}">${items
    .map(
      (a, i) =>
        `<span class="ib ${a.end ? "end" : ""} ${i === opts.sel ? "sel" : ""}" style="${opts.w ? `width:${opts.w}px` : ""}">${ic(a.icon, opts.iconSize || 24)}<small>${a.t}</small></span>`,
    )
    .join("")}</div>`;
}

// A: today's grouped buttons, tidied. One group is open to show what hides behind each.
function groups(open, phone) {
  const g = [
    ["Attack", "sword", "Mace"],
    ["Cast a spell", "flame", "4 spells"],
    ["Actions", "boot", "Dash, Dodge…"],
    ["Bonus action", "word", "Healing Word"],
  ];
  return `<div class="groups ${phone ? "ph" : ""}">${g
    .map(
      (x) =>
        `<span class="grp ${x[0] === open ? "open" : ""}">${ic(x[1], 22)}<span><b>${x[0]}</b><i>${x[2]}</i></span><span class="caret">▾</span></span>`,
    )
    .join("")}</div>`;
}

frame("d13-A-desktop", DESK, "A · desktop", () => `${bar()}
  <div class="book">
    ${leftFightPage({ hint: "Tap a square to move, a foe to attack" })}
    <section class="page right" style="padding:20px 30px 20px">
      <h2 class="turn-h">Your turn, ${HERO.short}</h2>
      <div style="margin:8px 0 10px">${econ()}</div>
      ${logNote()}
      <div style="margin-top:16px;position:relative">${groups("Actions")}
        <div class="pop" style="left:0;right:0;top:132px">
          ${ACTIONS.actions.slice(0, 5).map((a) => act(a, null)).join("")}
        </div>
      </div>
      <div style="height:12px"></div>${endTurn()}
    </section>
  </div>`, "desk");

frame("d13-B-desktop", DESK, "B · desktop", () => `${bar()}
  <div class="book">
    ${leftFightPage({ aim: { from: TOKENS[0], to: GW1 }, hint: "Guiding Bolt: tap Goblin Warrior 1, or press 1 again" })}
    <section class="page right" style="padding:20px 30px 20px">
      <h2 class="turn-h">Your turn, ${HERO.short}</h2>
      <div style="margin:8px 0 10px">${econ()}</div>
      ${logNote()}
      ${actionList({ short: true, tight: true, grid3: true, sel: 0 })}
      <div style="height:12px"></div>${endTurn()}
    </section>
  </div>`, "desk");

frame("d13-C-desktop", DESK, "C · desktop", () => `${bar()}
  <div class="book">
    ${leftFightPage({ aim: { from: TOKENS[0], to: GW1 } }, iconBar({ sel: 0, style: "margin-top:12px" }))}
    <section class="page right" style="padding:20px 30px 20px">
      <h2 class="turn-h">Your turn, ${HERO.short}</h2>
      <div style="margin:8px 0 10px">${econ()}</div>
      ${logNote()}
      <div class="h-sec" style="margin-top:14px">Guiding Bolt<small>chosen in the bar</small></div>
      <div class="rows"><div><span>Target</span><b>Goblin Warrior 1</b></div><div><span>To hit</span><b>+5 against AC 15</b></div><div><span>On a hit</span><b>4d6 radiant, next attack on it has Advantage</b></div><div><span>Costs</span><b>your action and a 1st-level slot (2 left)</b></div></div>
      <div class="h-sec" style="margin-top:14px">Turn order</div>${order()}
      <div class="h-sec" style="margin-top:10px">The party</div>${party(2)}
    </section>
  </div>`, "desk");

// Phones: the turn's start, then a square tapped (path, the foe's reach, Confirm).
const phoneMap = (o = {}) => map({ x0: 1, y0: 0, cols: 8, rows: 11, sq: 49.25, style: "border-width:0 0 3px;border-radius:0", tools: false, ...o });
const strip = (t) => `<div style="flex:none;padding:6px 14px;background:#e4d5b2;border-bottom:1px solid var(--line);font:15px/1.3 var(--font-ui);display:flex;justify-content:space-between"><b style="font:17px var(--font-head);color:var(--accent)">${t}</b><span class="muted">round 1</span></div>`;
const previewMap = () => phoneMap({ ...PREVIEW });
function confirmBar() {
  return `<div class="confirm"><span class="what"><b>Move here</b>15 ft, 15 ft left. Ends in Goblin Warrior 1's reach.</span><span class="pbtn">Cancel</span><span class="pbtn go">Move</span></div>`;
}

frame("d13-A-phone", PHONE, "A · phone", () => `${bar("phone")}${strip("Your turn, Dara")}
  <main style="flex:1;position:relative;overflow:hidden;background:#e9dfc4">${phoneMap()}
    <div class="sheet" style="height:300px"><div class="grab"></div><div class="body">
      <div style="margin:0 0 10px">${econ({ move: "30 ft" })}</div>
      ${groups("", true)}
      <div style="height:8px"></div>${endTurn(false)}
    </div></div>
  </main>`);

frame("d13-A-phone-preview", PHONE, "A · phone, square tapped", () => `${bar("phone")}${strip("Your turn, Dara")}
  <main style="flex:1;position:relative;overflow:hidden;background:#e9dfc4">${previewMap()}
    <div class="sheet" style="height:300px"><div class="grab"></div><div class="body">
      ${confirmBar()}
      <div style="height:12px"></div>
      <div style="opacity:.45">${groups("", true)}</div>
    </div></div>
  </main>`);

frame("d13-B-phone", PHONE, "B · phone", () => `${bar("phone")}${strip("Your turn, Dara")}
  <main style="flex:1;position:relative;overflow:hidden;background:#e9dfc4">${phoneMap()}
    <div class="sheet" style="height:400px"><div class="grab"></div><div class="body">
      <div style="margin:0 0 4px">${econ({ move: "30 ft" })}</div>
      <div class="h-sec" style="margin:8px 0 6px">Attacks and spells<small>your action</small></div>
      <div class="acts">${ACTIONS.attacks.map((a) => act(a, null)).join("")}</div>
      <div class="h-sec" style="margin:10px 0 6px">Other actions</div>
      <div class="acts grid2">${ACTIONS.actions.map((a) => act({ t: a.t }, null)).join("")}</div>
      <div class="scroll-fade"></div>
    </div></div>
  </main>`);

frame("d13-B-phone-preview", PHONE, "B · phone, square tapped", () => `${bar("phone")}${strip("Your turn, Dara")}
  <main style="flex:1;position:relative;overflow:hidden;background:#e9dfc4">${previewMap()}
    <div class="sheet" style="height:228px"><div class="grab"></div><div class="body">
      ${confirmBar()}
      <div class="h-sec" style="margin:12px 0 6px">Attacks and spells<small>pull up for all</small></div>
      <div class="acts">${act(ACTIONS.attacks[0], null)}</div>
      <div class="scroll-fade"></div>
    </div></div>
  </main>`);

frame("d13-C-phone", PHONE, "C · phone", () => `${bar("phone")}${strip("Your turn, Dara")}
  <main style="flex:1;position:relative;overflow:hidden;background:#e9dfc4">${phoneMap()}
    <div style="position:absolute;left:0;right:0;bottom:0;background:var(--paper),var(--bg);border-top:3px solid var(--gold);padding:10px 0 14px;z-index:5">
      <div style="padding:0 14px 8px">${econ({ move: "30 ft" })}</div>
      <div data-noaudit style="overflow:hidden;position:relative">${iconBar({ w: 70, style: "flex-wrap:nowrap;padding:0 10px;width:max-content" })}<div style="position:absolute;right:0;top:0;bottom:0;width:50px;background:linear-gradient(90deg,transparent,var(--bg))"></div></div>
      <p class="muted" style="margin:6px 14px 0;font:13px var(--font-ui)">12 buttons: swipe the bar sideways for Help, Hide and End turn.</p>
    </div>
  </main>`);

frame("d13-C-phone-preview", PHONE, "C · phone, square tapped", () => `${bar("phone")}${strip("Your turn, Dara")}
  <main style="flex:1;position:relative;overflow:hidden;background:#e9dfc4">${previewMap()}
    <div style="position:absolute;left:0;right:0;bottom:0;background:var(--paper),var(--bg);border-top:3px solid var(--gold);padding:12px 0 14px;z-index:5">
      <div style="padding:0 14px 10px">${confirmBar()}</div>
      <div data-noaudit style="overflow:hidden;opacity:.45">${iconBar({ w: 70, style: "flex-wrap:nowrap;padding:0 10px;width:max-content" })}</div>
    </div>
  </main>`);

/* ---------------- Decision 10: where the journal and the sheets live ---------------- */

const SHEET = {
  tiles: [["Armor Class", "16", ""], ["Hit Points", "10", "of 10"], ["Speed", "30", "feet"], ["Initiative", "+2", ""], ["Proficiency", "+2", ""], ["Hit Dice", "1d8", "of 1"]],
  abil: [["STR", "+1", 13], ["DEX", "+0", 10], ["CON", "+2", 14], ["INT", "−1", 8], ["WIS", "+3", 17], ["CHA", "+1", 13]],
};

function storyBook(style = "") {
  return `<div class="book" style="${style}">
    <section class="page left"><div class="plate" style="flex:1;${art(STORY.art)};background-position:center 40%"></div>
      <p class="plate-cap">The Old Road, at the edge of the pines</p></section>
    <section class="page right"><h1 class="scene-title">${STORY.title}</h1>
      <p class="scene-sub">You play ${HERO.name}, a Human Cleric</p>${narration(STORY.paras)}${ornament()}${choices(STORY.choices)}</section>
  </div>`;
}
function fightBook(style = "") {
  return `<div class="book" style="${style}">${leftFightPage({})}
    <section class="page right" style="padding:20px 30px 20px"><h2 class="turn-h">Your turn, ${HERO.short}</h2>
      <div style="margin:8px 0 10px">${econ()}</div>${logNote()}${actionList({ short: true, tight: true, grid3: true })}
      <div style="height:12px"></div>${endTurn()}</section></div>`;
}

function sheetBody(o = {}) {
  const cols = o.narrow ? 3 : 6;
  return `<div style="display:flex;align-items:baseline;justify-content:space-between;gap:8px">
      <h2 style="margin:0;font:${o.narrow ? 30 : 34}px/1 var(--font-title);color:var(--accent)">${HERO.name}</h2>
      ${o.print === false ? "" : `<span class="muted" style="font:14px var(--font-ui)">Print · PDF</span>`}</div>
    <p class="scene-sub" style="margin:4px 0 10px">${HERO.line} · Level 1, 0 XP</p>
    <div class="tiles" style="grid-template-columns:repeat(${cols},1fr)">${SHEET.tiles.map((t) => `<div class="tile"><small>${t[0]}</small><b>${t[1]}</b><i>${t[2] || "&nbsp;"}</i></div>`).join("")}</div>
    <div class="h-sec">Abilities</div>
    <div class="tiles" style="grid-template-columns:repeat(${cols},1fr)">${SHEET.abil.map((t) => `<div class="tile"><small>${t[0]}</small><b>${t[1]}</b><i>${t[2]}</i></div>`).join("")}</div>
    <div class="h-sec">Spells<small>save DC 13 · attack +5 · 1st-level slots ●●</small></div>
    <div class="rows"><div><span>Cantrips</span><b>Sacred Flame, Guidance, Light, Spare the Dying</b></div><div><span>Prepared</span><b>Bless, Cure Wounds, Guiding Bolt, Healing Word</b></div></div>
    <div class="h-sec">Equipment<small>66 of 195 lb</small></div>
    <div class="rows"><div><span>Mace</span><b>+3 · 1d6+1</b></div><div><span>Shortbow</span><b>+2 · 1d6</b></div><div><span>Scale Mail, Shield</span><b>worn</b></div></div>
    <div class="h-sec">Skills and feats</div>
    <div class="rows"><div><span>Insight, Medicine, Perception</span><b>+5</b></div><div><span>Persuasion · Religion</span><b>+3 · +1</b></div><div><span>Alert</span><b>Initiative +2, swap with an ally</b></div></div>`;
}

const ROLLS = [
  ["13", "", "Goblin Warrior 2 → Sera, Shortbow", "13 + 4 = 17 against AC 15", "hit", "ok"],
  ["4", "low", "Sera takes piercing damage", "1d6 + 2", "4", ""],
  ["7", "low", "Sera → Goblin Warrior 1, Shortbow", "7 + 4 = 11 against AC 15", "miss", "no"],
  ["20", "crit", "Ivy → Goblin Warrior 2, Light Crossbow", "a natural 20 against AC 15", "critical", "ok"],
  ["8", "", "Goblin Warrior 2 takes piercing damage", "2d8 + 2 = 8, 2 HP left", "8", ""],
  ["9", "", "Dara, Perception check", "9 + 5 = 14 against DC 12", "success", "ok"],
];
function journalBody(o = {}) {
  return `<div class="tabs" style="margin-bottom:10px">${["Story", "Rolls", "Leads"].map((t) => `<span class="${t === "Rolls" ? "on" : ""}">${t}</span>`).join("")}</div>
    <div class="h-sec" style="margin-top:4px">Round 1<small>newest first</small></div>
    ${ROLLS.slice(0, o.few || 6).map((r) => `<div class="roll"><span class="die ${r[1]}">${r[0]}</span><span><b>${r[2]}</b><br><span class="muted">${r[3]}</span></span><span class="res ${r[5]}">${r[4]}</span></div>`).join("")}`;
}
function partyTabs(narrow) {
  return `<div class="tabs">${PARTY.map((p) => `<span class="${p.now ? "on" : ""}" style="${narrow ? "padding:0 12px" : ""}">${narrow ? p.name.split(" ")[0] : p.name}</span>`).join("")}</div>`;
}
const closeBtn = `<span class="pbtn" style="padding:0;width:48px" aria-label="Close">${ic("close", 22)}</span>`;

// A: a drawer over the left page, so the story's words and choices stay in view.
function drawer(inner) {
  return `<aside style="position:absolute;left:18px;top:70px;bottom:18px;width:622px;z-index:9;background:var(--paper),var(--bg);border-right:3px solid var(--line);box-shadow:12px 0 28px rgb(20 10 0 / 45%);border-radius:4px 0 0 6px;padding:18px 26px;overflow:hidden">${inner}<div class="scroll-fade"></div></aside>`;
}
frame("d10-A-sheet-desktop", DESK, "A · sheet · desktop", () => `${bar()}${storyBook()}
  ${drawer(`<div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:12px">${partyTabs()}${closeBtn}</div>${sheetBody()}`)}`, "desk");
frame("d10-A-journal-desktop", DESK, "A · journal · desktop", () => `${bar()}${fightBook()}
  ${drawer(`<div style="display:flex;justify-content:space-between;align-items:center"><h2 style="margin:0;font:34px var(--font-title);color:var(--accent)">Journal</h2>${closeBtn}</div>${journalBody()}`)}`, "desk");

function bottomSheet(inner, h = 640) {
  return `<div style="position:absolute;inset:52px 0 0;background:rgb(20 12 5 / 35%);z-index:8"></div>
  <div class="sheet" style="height:${h}px;z-index:9"><div class="grab"></div><div class="body">${inner}<div class="scroll-fade"></div></div></div>`;
}
function phoneStory() {
  return `<div class="plate" style="flex:none;height:150px;margin:0;border:0;${art(STORY.art)};background-position:center 35%"></div>
  <main style="flex:1;min-height:0;position:relative;overflow:hidden;padding:14px 18px 0"><h1 class="scene-title" style="font-size:26px">${STORY.title}</h1>${narration(STORY.paras, "small")}</main>
  <div class="pin">${choices(STORY.choices)}</div>`;
}
function phoneFight() {
  return `<main style="flex:1;position:relative;overflow:hidden;background:#e9dfc4">${phoneMap()}</main>`;
}
frame("d10-A-sheet-phone", PHONE, "A · sheet · phone", () => `${bar("phone")}${phoneStory()}
  ${bottomSheet(`<div style="margin-bottom:12px;display:flex;justify-content:space-between;align-items:center">${partyTabs(true)}</div>${sheetBody({ narrow: true, print: false })}`)}`);
frame("d10-A-journal-phone", PHONE, "A · journal · phone", () => `${bar("phone")}${phoneFight()}
  ${bottomSheet(`<h2 style="margin:0 0 10px;font:30px/1 var(--font-title);color:var(--accent)">Journal</h2>${journalBody()}`, 560)}`);

// B: a rail always on the right; opening a sheet widens it and squeezes the book.
function rail(open) {
  return `<nav class="rail">${PARTY.map((p) => `<span class="rp ${open === p.id ? "on" : ""}"><span class="face">${p.id}</span><i style="--hp:${(100 * p.hp) / p.max}%"></i></span>`).join("")}
    <span class="rp ${open === "J" ? "on" : ""}" style="margin-top:auto"><span class="face" style="background:var(--leather)">${ic("journal", 20)}</span></span></nav>`;
}
frame("d10-B-sheet-desktop", DESK, "B · sheet · desktop", () => `${bar({}, { noJournal: true })}
  <div style="flex:1;min-height:0;display:flex">${storyBook("margin-right:10px")}
    <aside class="railpanel" style="width:440px">${sheetBody({ narrow: true })}<div class="scroll-fade"></div></aside>${rail("D")}</div>`, "desk");
frame("d10-B-journal-desktop", DESK, "B · journal · desktop", () => `${bar({}, { noJournal: true })}
  <div style="flex:1;min-height:0;display:flex">${fightBook("margin-right:10px")}
    <aside class="railpanel" style="width:440px"><h2 style="margin:0 0 10px;font:32px var(--font-title);color:var(--accent)">Journal</h2>${journalBody()}<div class="scroll-fade"></div></aside>${rail("J")}</div>`, "desk");
frame("d10-B-sheet-phone", PHONE, "B · sheet · phone", () => `${bar("phone", { noJournal: true })}
  <div style="flex:1;min-height:0;display:flex;position:relative"><div style="flex:1;min-width:0;display:flex;flex-direction:column">${phoneStory()}</div>${rail("D")}
  <aside class="railpanel" style="position:absolute;right:60px;top:0;bottom:0;width:330px;z-index:7;padding:14px 14px">${sheetBody({ narrow: true, print: false })}<div class="scroll-fade"></div></aside></div>`);
frame("d10-B-journal-phone", PHONE, "B · journal · phone", () => `${bar("phone", { noJournal: true })}
  <div style="flex:1;min-height:0;display:flex;position:relative"><div style="flex:1;min-width:0;display:flex;flex-direction:column;overflow:hidden">${phoneFight()}</div>${rail("J")}
  <aside class="railpanel" style="position:absolute;right:60px;top:0;bottom:0;width:330px;z-index:7;padding:14px 14px"><h2 style="margin:0 0 10px;font:28px var(--font-title);color:var(--accent)">Journal</h2>${journalBody()}<div class="scroll-fade"></div></aside></div>`);

// C: pages of the book; ribbons on the book's edge turn to them.
function ribbons(on) {
  return `<div class="ribbons">${["Story", "Dara", "Sera", "Tobin", "Ivy", "Journal"].map((r) => `<span class="${r === on ? "on" : ""}">${r}</span>`).join("")}</div>`;
}
const backLink = `<span class="pbtn" style="gap:6px;padding:0 14px 0 8px">${ic("back", 20)} Back to the story</span>`;
frame("d10-C-sheet-desktop", DESK, "C · sheet · desktop", () => `${bar()}
  <div class="book" style="margin-right:64px">
    <section class="page left">${backLink}<div style="height:12px"></div>
      <h2 style="margin:0;font:40px/1 var(--font-title);color:var(--accent)">${HERO.name}</h2>
      <p class="scene-sub" style="margin:4px 0 12px">${HERO.line} · Level 1, 0 XP</p>
      <div class="tiles" style="grid-template-columns:repeat(3,1fr)">${SHEET.tiles.map((t) => `<div class="tile"><small>${t[0]}</small><b>${t[1]}</b><i>${t[2] || "&nbsp;"}</i></div>`).join("")}</div>
      <div class="h-sec">Abilities</div>
      <div class="tiles" style="grid-template-columns:repeat(6,1fr)">${SHEET.abil.map((t) => `<div class="tile"><small>${t[0]}</small><b>${t[1]}</b><i>${t[2]}</i></div>`).join("")}</div>
      <div class="h-sec">Skills and feats</div><div class="rows"><div><span>Insight, Medicine, Perception</span><b>+5</b></div><div><span>Persuasion · Religion</span><b>+3 · +1</b></div><div><span>Alert</span><b>Initiative +2</b></div></div>
    </section>
    <section class="page right">
      <div class="h-sec" style="margin-top:0">Spells<small>save DC 13 · attack +5</small></div>
      <div class="rows"><div><span>1st-level slots</span><b>●●</b></div><div><span>Cantrips</span><b>Sacred Flame, Guidance, Light, Spare the Dying</b></div><div><span>Prepared</span><b>Bless, Cure Wounds, Guiding Bolt, Healing Word</b></div></div>
      <div class="h-sec">Equipment<small>66 of 195 lb</small></div>
      <div class="rows"><div><span>Mace</span><b>+3 · 1d6+1</b></div><div><span>Shortbow</span><b>+2 · 1d6</b></div><div><span>Scale Mail</span><b>worn</b></div><div><span>Shield</span><b>worn</b></div><div><span>Holy symbol, rations, rope</span><b></b></div></div>
      <div class="h-sec">Background</div><p style="margin:0;font:15px/1.4 var(--font-ui)">Acolyte: Insight and Religion; Magic Initiate (Cleric).</p>
    </section>${ribbons("Dara")}
  </div>`, "desk");
frame("d10-C-journal-desktop", DESK, "C · journal · desktop", () => `${bar()}
  <div class="book" style="margin-right:64px">
    <section class="page left">${backLink}<div style="height:12px"></div>
      <h2 style="margin:0 0 8px;font:40px/1 var(--font-title);color:var(--accent)">Journal</h2>
      <div class="h-sec">The story so far</div>
      <div class="narr small" style="font-size:16px">${STORY.paras.map((p) => `<p>${p}</p>`).join("")}<p><i>You checked the treeline: 14 against DC 12.</i></p><p>${FIGHT.text}</p></div>
    </section>
    <section class="page right">${journalBody()}</section>${ribbons("Journal")}
  </div>`, "desk");
frame("d10-C-sheet-phone", PHONE, "C · sheet · phone", () => `${bar("phone")}
  <div style="flex:none;padding:8px 10px;display:flex;gap:8px;align-items:center;border-bottom:1px solid var(--line)">${backLink}</div>
  <div data-noaudit style="flex:none;padding:8px 10px;overflow:hidden">${partyTabs(true)}</div>
  <main style="flex:1;min-height:0;position:relative;overflow:hidden;padding:6px 16px">${sheetBody({ narrow: true, print: false })}<div class="scroll-fade"></div></main>`);
frame("d10-C-journal-phone", PHONE, "C · journal · phone", () => `${bar("phone")}
  <div style="flex:none;padding:8px 10px;border-bottom:1px solid var(--line)">${backLink}</div>
  <main style="flex:1;min-height:0;position:relative;overflow:hidden;padding:12px 16px"><h2 style="margin:0 0 10px;font:30px/1 var(--font-title);color:var(--accent)">Journal</h2>${journalBody()}<div class="scroll-fade"></div></main>`);

/* ---------------- Decision 6: one story screen at three sizes ---------------- */

const desktopStory = () => `${bar()}${storyBook()}`;
function zoomed(size, label) {
  const s = size.w / DESK.w;
  const top = Math.round((size.h - DESK.h * s) / 2);
  return `<div style="flex:1;position:relative;background:#111">
    <div style="position:absolute;left:0;top:${top}px;width:${DESK.w}px;height:${DESK.h}px;transform:scale(${s});transform-origin:0 0">
      <div class="frame desk" style="width:${DESK.w}px;height:${DESK.h}px">${desktopStory()}</div></div>
    <p style="position:absolute;left:20px;right:20px;top:${top + DESK.h * s + 24}px;margin:0;color:#bbb;font:${size.w < 500 ? 15 : 20}px/1.4 var(--font-ui)">${label}</p></div>`;
}
function tabletStory() {
  return `${bar()}
  <div class="plate" style="flex:none;height:330px;margin:0;border:0;${art(STORY.art)};background-position:center 40%"></div>
  <main style="flex:1;min-height:0;padding:24px 44px 0;position:relative;overflow:hidden">
    <h1 class="scene-title" style="font-size:34px">${STORY.title}</h1><p class="scene-sub">You play ${HERO.name}, a Human Cleric</p>
    <div style="font-size:19px">${narration(STORY.paras)}</div></main>
  <div class="pin" style="padding:14px 44px 22px">${choices(STORY.choices)}</div>`;
}

frame("d6-A-desktop", DESK, "A · desktop", desktopStory, "desk");
frame("d6-A-tablet", TABLET, "A · tablet", () => zoomed(TABLET, "The desktop page zoomed to fit an upright tablet: its text is about 11 pixels tall, and half the screen is empty."));
frame("d6-A-phone", PHONE, "A · phone", () => zoomed(PHONE, "The same page zoomed to fit a phone: its text is about 5 pixels tall and its buttons about 15. Unplayable without pinching."));
frame("d6-B-desktop", DESK, "B · desktop", desktopStory, "desk");
frame("d6-B-tablet", TABLET, "B · tablet", tabletStory);
frame("d6-B-phone", PHONE, "B · phone", () => `${bar("phone")}${phoneStory()}`);
frame("d6-C-desktop", DESK, "C · desktop, full screen", () => `
  <div style="position:absolute;top:10px;left:50%;transform:translateX(-50%);z-index:9;background:rgb(20 14 8 / 85%);color:#eee5ce;font:14px var(--font-ui);padding:8px 14px;border-radius:16px">Full screen · press Esc or F11 for a window</div>
  <div style="position:absolute;top:14px;right:18px;z-index:9;display:flex;gap:8px">
    <span class="pbtn" style="background:rgb(43 29 20 / 88%);color:#eee5ce;border-color:#c9ad6a;font-size:16px;gap:8px">HP 10/10 · AC 16</span>
    <span class="pbtn" style="background:rgb(43 29 20 / 88%);color:#eee5ce;border-color:#c9ad6a;padding:0;width:48px">${ic("menu", 22)}</span></div>
  ${storyBook("margin:58px 24px 22px")}`, "desk");
frame("d6-C-tablet", TABLET, "C · tablet", tabletStory);
frame("d6-C-phone", PHONE, "C · phone", () => `${bar("phone")}${phoneStory()}`);
