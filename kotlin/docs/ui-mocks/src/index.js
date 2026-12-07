/* The gallery: every decision a player would see, its options side by side, drawn live from the same screens. */
"use strict";

const GALLERY = [
  { pid: "d7", frames: (k) => [[`d7-${k}-story-desktop`, `d7-${k}-fight-desktop`], [`d7-${k}-story-phone`, `d7-${k}-fight-phone`]] },
  { pid: "d13", frames: (k) => [[`d13-${k}-desktop`], [`d13-${k}-phone`, `d13-${k}-phone-preview`]] },
  { pid: "d10", frames: (k) => [[`d10-${k}-sheet-desktop`], [`d10-${k}-sheet-phone`, `d10-${k}-journal-phone`]] },
  { pid: "d6", frames: (k) => [[`d6-${k}-desktop`], [`d6-${k}-tablet`, `d6-${k}-phone`]] },
  { pid: "d9", lede: "Six seconds of play under each option, looping: Dara steps forward, rolls the d20 for Guiding Bolt, sees the hit, and the page changes to the camp.", frames: (k) => [[`live-d9-${k}-desktop`], [`live-d9-${k}-phone`]] },
];

const FINDINGS = [
  ["7", "On a phone the three layouts come out nearly the same, as the decisions say. In a fight, C's fixed dock is as quick as B's pulled-up sheet (everything one tap away, nothing to drag) but drops the hit and damage numbers; A is the worst, since reading the actions scrolls the map away. B wins on desktop and tablet, where the first release is."],
  ["7", "B's left page is tall, and the shipped paintings are wide: the page shows only their middle third. B needs either taller crops of the art or a wide plate with something under it."],
  ["13", "B's full list fits the right page only with the plain actions as short buttons in three columns. A character with more spells or features will need the list to scroll or fold, so B should allow that from the start."],
  ["13", "C's icon bar needs twelve labelled icons for a level-1 cleric: two rows on desktop, a sideways scroll on a phone."],
  ["10", "A works best when the drawer opens over the picture or map page, never over the choices: the story stays readable and playable behind it. That sharpens the recommendation."],
  ["9", "B's page turn takes nearly a second at every scene change, which adds up over a session. The 3D die here is drawn with the browser's 3D; Compose has none, so in the real game B needs a pre-rendered animation or a 3D library, as the decisions say."],
];

const TECH = [
  ["1", "The UI toolkit", "Compose Multiplatform", "The player sees the same parchment whichever toolkit draws it. Compose is one language with the game and runs the same screens on phones later."],
  ["2", "How UI slices are checked", "behaviour and screenshot tests", "Pictures like these, made by the build for every screen at desktop and phone size, so a broken layout shows before you see it."],
  ["3", "How a screen holds its state", "one state per screen", "How the code is arranged. It keeps screens testable and loses nothing when a phone rebuilds a screen."],
  ["4", "Moving between screens", "our own small stack", "Seven screens need one back button; a navigation library is more than a game needs."],
  ["5", "Building the look", "Material underneath, parchment on top", "The player sees parchment either way. Material brings keyboard focus, screen readers and 48dp touch areas for free."],
  ["8", "Playing by keyboard", "today's keys and the whole board", "Adds keys, changes nothing on screen. Touch stays the main way on phones."],
  ["12", "How D&D's views reach the UI", "generic views", "Where the code for the board lives. It looks the same to the player."],
  ["14", "Packaging and signing", "the desktop installers", "Affects installing, not playing. The one real choice left for you is whether to pay to sign the app, so macOS and Windows stop warning on first launch."],
  ["15", "Checking for desktop-only code", "an Android compile check", "A safety net in the build, invisible to the player, that keeps the phone port possible."],
];

function renderIndex() {
  document.body.className = "page";
  const W = 1500;
  const colW = Math.floor((W - 80) / 3);
  let html = `<div class="wrap" style="width:${W}px">
    <header class="ph"><p class="crumb">Re-roll · Kotlin UI</p>
      <h1>The UI choices, as screens</h1>
      <p class="lede">Each decision from <i>ui-decisions.md</i> that a player would see, drawn as real moments of play: a story scene,
      a fight, the character sheet. Options sit side by side, the recommended one marked. Click any screen to open it at full
      size, or a decision's title for all its screens. These mocks show layout and feel; the real screens will be drawn in
      Compose Multiplatform.</p></header>`;
  for (const g of GALLERY) {
    const p = PAGES[g.pid];
    html += `<section class="dec"><h2><a href="${g.pid}.html">${p.title}</a></h2><p class="lede">${g.lede || p.short} <a class="ovl" href="${g.pid}-overview.png">The overview picture</a></p>
      ${g.pid === "d9" ? '<p><button id="playpause" class="pp" style="margin:0">Pause the motion</button></p>' : ""}
      <div class="row" style="grid-template-columns:repeat(3,${colW}px)">`;
    for (const o of p.options) {
      const [desk, phones] = g.frames(o.key);
      html += `<div class="cell" style="display:block">${optionHead(o, false)}
        <div class="stack">${desk.map((id) => scaled(FRAMES[id], colW / FRAMES[id].w, `${g.pid}.html?frame=${id}`)).join("")}</div>
        <div class="phones">${phones
          .map((id) => scaled(FRAMES[id], Math.min((colW - 12 * (phones.length - 1)) / phones.length / FRAMES[id].w, 380 / FRAMES[id].h), `${g.pid}.html?frame=${id}`))
          .join("")}</div></div>`;
    }
    html += `</div></section>`;
  }
  html += `<section class="dec"><h2>What the pictures showed</h2><ul class="find">${FINDINGS.map((f) => `<li><b>Decision ${f[0]}.</b> ${f[1]}</li>`).join("")}</ul></section>
    <section class="dec"><h2>The decisions with nothing to see</h2>
    <p class="lede">Decisions 1 to 5, 8, 12, 14 and 15 are about how the game is built, not how it looks, so they have no mocks.
    The recommendation stands for each, for the reason given.</p>
    <table class="tech">${TECH.map((t) => `<tr><td>${t[0]}</td><td><b>${t[1]}</b><br><span class="muted">recommended: ${t[2]}</span></td><td>${t[3]}</td></tr>`).join("")}</table></section>
    ${credits()}</div>`;
  document.getElementById("app").innerHTML = html;
}
