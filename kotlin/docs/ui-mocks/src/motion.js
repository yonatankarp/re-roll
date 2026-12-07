/* Decision 9: motion and dice. One 6-second loop per option, all in CSS keyframes:
   Dara's token moves, the d20 for Guiding Bolt rolls and lands on 14, the result shows, and the page changes to the camp.
   Stills pause every animation at a time T (document.getAnimations), so the PNGs are exact moments of the same loop. */
"use strict";

const LOOP = 6; // seconds

const CAMP = {
  title: "Camp in the Pines",
  art: "camp",
  text: "With the goblins scattered, you make camp in the pines and tend your wounds. A peddler's mule is tethered by the fire.",
  choices: [{ t: "Take an hour's rest and move on", s: "Short rest" }, { t: "Sleep through the night", s: "Long rest" }, { t: "Trade with Tam the peddler", s: "Opens the shop" }],
};

/* The 3D die: an icosahedron's 20 faces as flat triangles, placed once by geometry; CSS only turns the whole. */
function icosahedron(edge) {
  const p = (1 + Math.sqrt(5)) / 2;
  const V = [];
  for (const a of [-1, 1]) for (const b of [-p, p]) V.push([0, a, b], [a, b, 0], [b, 0, a]);
  const d = (u, v) => Math.hypot(u[0] - v[0], u[1] - v[1], u[2] - v[2]);
  const faces = [];
  for (let i = 0; i < 12; i += 1)
    for (let j = i + 1; j < 12; j += 1)
      for (let k = j + 1; k < 12; k += 1)
        if ([d(V[i], V[j]), d(V[j], V[k]), d(V[i], V[k])].every((x) => Math.abs(x - 2) < 1e-6)) faces.push([V[i], V[j], V[k]]);
  const s = edge / 2;
  const norm = (v) => {
    const l = Math.hypot(...v);
    return v.map((x) => x / l);
  };
  const cross = (a, b) => [a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]];
  return faces.map((f) => {
    const c = [0, 1, 2].map((i) => (f[0][i] + f[1][i] + f[2][i]) / 3);
    const n = norm(c);
    const e2 = norm(c.map((x, i) => x - f[0][i])); // apex at the top of the triangle, base below
    const e1 = cross(e2, n);
    return { c: c.map((x) => x * s), n, e1, e2 };
  });
}

function die3d(size = 112, landing = 14) {
  const edge = size / 1.902 * 1.0;
  const a = edge;
  const h = (a * Math.sqrt(3)) / 2;
  const faces = icosahedron(a);
  // Number the faces so that `landing` is the first; it is the one turned to face the viewer.
  const target = faces[0];
  const R = [target.e1, target.e2, target.n]; // rows: maps the face's own axes onto the screen's
  const rot = (v) => R.map((row) => row[0] * v[0] + row[1] * v[1] + row[2] * v[2]);
  const L = [-0.35, -0.6, 0.72];
  const nums = [landing, 3, 17, 8, 20, 1, 11, 6, 15, 9, 2, 19, 12, 5, 16, 10, 7, 13, 4, 18];
  const html = faces
    .map((f, i) => {
      const fn = rot(f.n);
      const lit = 0.42 + 0.58 * Math.max(0, fn[0] * L[0] + fn[1] * L[1] + fn[2] * L[2]);
      const col = `rgb(${Math.round(150 * lit + 20)} ${Math.round(40 * lit + 10)} ${Math.round(28 * lit + 8)})`;
      const m = [...f.e1, 0, ...f.e2, 0, ...f.n, 0, ...f.c, 1].map((x) => +x.toFixed(5)).join(",");
      return `<div class="tri" style="width:${a}px;height:${h}px;left:${-a / 2}px;top:${(-2 * h) / 3}px;transform-origin:${a / 2}px ${(2 * h) / 3}px;transform:matrix3d(${m});background:${col}"><b style="top:${(2 * h) / 3}px">${nums[i]}</b></div>`;
    })
    .join("");
  const M = `matrix3d(${[0, 1, 2].map((j) => [R[0][j], R[1][j], R[2][j], 0]).flat().concat([0, 0, 0, 1]).map((x) => +x.toFixed(5)).join(",")})`;
  // var() inside @keyframes is not reliable, so the landing turn is written into the keyframes themselves.
  const css = `<style>@keyframes tumble {
    0%, 12% { transform: translate3d(260px, -40px, 0) rotateX(1080deg) rotateY(720deg) rotateZ(260deg) ${M}; }
    34%, 100% { transform: translate3d(0, 0, 0) rotateX(0deg) rotateY(0deg) rotateZ(0deg) ${M}; }
  }</style>`;
  return { html, M, css };
}

function flatDie(size = 96) {
  const strip = [7, 19, 3, 12, 5, 16, 9, 14];
  return `<div class="fdie" style="width:${size}px;height:${size}px">
    <svg viewBox="0 0 100 100" width="${size}" height="${size}"><polygon points="50,3 93,27 93,73 50,97 7,73 7,27" fill="#7a1f12" stroke="#3b0e07" stroke-width="3"/>
    <polygon points="50,22 78,68 22,68" fill="#9c2b1b" stroke="#e9c97a" stroke-width="1.6"/>
    <path d="M50 3L50 22M93 27L78 68M7 27L22 68M93 73L78 68M7 73L22 68M50 97L50 82" stroke="#e9c97a" stroke-width="1.4" opacity=".7"/></svg>
    <div class="fwin"><div class="fstrip">${strip.map((n) => `<span>${n}</span>`).join("")}</div></div></div>`;
}

function resultCard() {
  return `<div class="rcard"><small>Guiding Bolt · spell attack</small><b>14 + 5 = 19</b><span>against AC 15: <em>a hit</em></span><span class="muted">Goblin Warrior 1 takes 4d6 radiant</span></div>`;
}

function campBookPages() {
  return {
    left: `<section class="page left"><div class="plate" style="flex:1;${art(CAMP.art)};background-position:center"></div><p class="plate-cap">${CAMP.title}</p></section>`,
    right: `<section class="page right"><h1 class="scene-title">${CAMP.title}</h1><p class="scene-sub">After the ambush</p>${narration([CAMP.text])}${ornament()}${choices(CAMP.choices)}</section>`,
  };
}
const movingTokens = () => TOKENS.map((t) => (t.id === "D" ? { ...t, cls: "mv" } : t));

function motionDesktop(k) {
  const d = die3d(112);
  const fightRight = `<section class="page right" style="padding:20px 30px 20px"><h2 class="turn-h">Your turn, ${HERO.short}</h2>
    <div style="margin:8px 0 10px">${econ()}</div>${logNote()}${actionList({ short: true, tight: true, grid3: true, sel: 0 })}<div style="height:12px"></div>${endTurn()}</section>`;
  const camp = campBookPages();
  const left = leftFightPage({ tokens: movingTokens(), aim: { from: { x: 4, y: 5 }, to: GW1 } });
  const dieHtml =
    k === "B"
      ? `<div class="d3wrap" style="left:300px;top:395px"><div class="d3shadow"></div><div class="d3hop"><div class="d3">${d.html}</div>${d.css}</div></div>`
      : `<div class="fwrap" style="left:250px;top:345px">${k === "A" ? flatDie(100) : `<div class="cdie">${flatDie(100)}</div>`}</div>`;
  const leafOrRight =
    k === "B"
      ? `<div class="leaf"><div class="face front">${fightRight}</div><div class="face back">${camp.left}</div></div>`
      : fightRight;
  return `${bar()}<div class="mstage mo-${k}">
    <div class="layer next"><div class="book">${camp.left}${camp.right}</div></div>
    <div class="layer cur"><div class="book">${left}${k === "B" ? "<div></div>" : leafOrRight}</div>
      ${dieHtml}<div class="rwrap" style="left:372px;top:410px">${resultCard()}</div></div>
    ${k === "B" ? `<div class="layer top"><div class="book ghost"><div></div>${leafOrRight}</div></div>` : ""}
  </div>`;
}

function motionPhone(k) {
  const d = die3d(96);
  const campPhone = `<div class="plate" style="flex:none;height:170px;margin:0;border:0;${art(CAMP.art)};background-position:center"></div>
    <main style="flex:1;padding:14px 18px 0"><h1 class="scene-title" style="font-size:26px">${CAMP.title}</h1>${narration([CAMP.text], "small")}</main>
    <div class="pin">${choices(CAMP.choices)}</div>`;
  const fight = `${strip("Your turn, Dara")}<div style="flex:1;position:relative;overflow:hidden;background:#e9dfc4">${phoneMap({ tokens: movingTokens(), aim: { from: { x: 4, y: 5 }, to: GW1 } })}
    <div class="sheet" style="height:300px"><div class="grab"></div><div class="body"><div class="acts">${ACTIONS.attacks.map((a, i) => act(a, null, i === 0 ? "sel" : "")).join("")}</div></div></div></div>`;
  const dieHtml =
    k === "B"
      ? `<div class="d3wrap" style="left:170px;top:330px"><div class="d3shadow"></div><div class="d3hop"><div class="d3">${d.html}</div>${d.css}</div></div>`
      : `<div class="fwrap" style="left:120px;top:280px">${k === "A" ? flatDie(92) : `<div class="cdie">${flatDie(92)}</div>`}</div>`;
  return `${bar("phone")}<div class="mstage mo-${k} phone">
    <div class="layer next" style="display:flex;flex-direction:column">${campPhone}</div>
    <div class="layer cur" style="display:flex;flex-direction:column">${fight}${dieHtml}<div class="rwrap" style="left:60px;top:400px">${resultCard()}</div></div>
  </div>`;
}

for (const k of ["A", "B", "C"]) {
  frame(`live-d9-${k}-desktop`, DESK, `${k} · desktop`, () => motionDesktop(k), "desk");
  frame(`live-d9-${k}-phone`, PHONE, `${k} · phone`, () => motionPhone(k));
  for (const t of ["1.5", "2.8", "4.0", "5.5"]) {
    FRAMES[`d9-${k}-desktop-t${t}`] = { ...FRAMES[`live-d9-${k}-desktop`], id: `d9-${k}-desktop-t${t}`, t: +t, title: `${k} · desktop at ${t} s` };
  }
  for (const t of ["1.5", "4.25"]) {
    FRAMES[`d9-${k}-phone-t${t}`] = { ...FRAMES[`live-d9-${k}-phone`], id: `d9-${k}-phone-t${t}`, t: +t, title: `${k} · phone at ${t} s` };
  }
}

// Freeze the loop at T seconds, inside one element or the whole page. The moment is then written as plain styles:
// Chrome can drop a paused 3D animation from a capture, while static transforms always paint.
function freeze(root, t) {
  const anims = root.getAnimations({ subtree: true });
  anims.forEach((a) => {
    a.pause();
    a.currentTime = t * 1000;
  });
  const states = [...new Set(anims.map((a) => a.effect.target))].map((el) => {
    const c = getComputedStyle(el);
    return [el, c.transform, c.opacity, c.translate, c.scale];
  });
  states.forEach(([el, transform, opacity, translate, scale]) => Object.assign(el.style, { animation: "none", transform, opacity, translate, scale }));
}
function afterRender(q) {
  const id = q.get("frame");
  if (id && FRAMES[id] && FRAMES[id].t !== undefined) freeze(document.body, FRAMES[id].t);
  document.querySelectorAll("[data-t]").forEach((el) => freeze(el, +el.dataset.t));
  const btn = document.getElementById("playpause");
  if (btn) {
    const live = () => [...document.querySelectorAll("[data-live]")].flatMap((el) => el.getAnimations({ subtree: true }));
    const set = (play) => {
      live().forEach((a) => (play ? a.play() : a.pause()));
      btn.textContent = play ? "Pause the motion" : "Play the motion";
      btn.dataset.playing = play ? "1" : "";
    };
    btn.onclick = () => set(!btn.dataset.playing);
    set(!matchMedia("(prefers-reduced-motion: reduce)").matches);
  }
}

PAGES.d9 = {
  title: "Decision 9. Motion and dice",
  lede: "The same six seconds of play under each option, looping: Dara steps forward, rolls the d20 for Guiding Bolt (it lands on 14), sees the hit, and the page changes to the camp. Below the moving screens, the same loop stopped at four moments.",
  short: "Six seconds of play under each option, stopped at four moments: the roll, the result, the page changing, the next scene.",
  options: [
    { key: "A", name: "Quiet, a flat die", rec: true, cap: "A drawn d20 spins and lands; pages fade in a quarter second. Smooth everywhere, cheap on a phone's battery." },
    { key: "B", name: "Rich, a 3D die", cap: "A real tumbling d20 and a turning page: the most dramatic. More to build, heavier on phones, and slower to get through." },
    { key: "C", name: "No motion", cap: "Instant: the number appears, the page cuts. Fastest to play, but it feels like a form, not a game." },
  ],
  live: true,
  rows: [
    { label: "1. The die is rolling (1.5 s in)", frames: (k) => [`d9-${k}-desktop-t1.5`], note: (k) => ({ A: "The flat die spins, its number flicking.", B: "The 3D die tumbles and bounces across the map.", C: "No roll to watch: the result is already there." })[k] },
    { label: "2. The result (2.8 s)", frames: (k) => [`d9-${k}-desktop-t2.8`], note: (k) => ({ A: "Landed on 14; the card fades in.", B: "Landed on 14; the card flips over.", C: "The same card, shown at once." })[k] },
    { label: "3. The page changes (4.0 s)", frames: (k) => [`d9-${k}-desktop-t4.0`], note: (k) => ({ A: "The fade is over in a quarter second.", B: "The page is mid-turn: it takes nearly a second.", C: "Cut straight to the camp." })[k] },
    { label: "4. The next scene (5.5 s)", frames: (k) => [`d9-${k}-desktop-t5.5`] },
    { label: "Phone: rolling (1.5 s) and the page changing (4.25 s)", frames: (k) => [`d9-${k}-phone-t1.5`, `d9-${k}-phone-t4.25`], maxH: 480 },
  ],
};
