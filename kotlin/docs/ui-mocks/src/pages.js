/* The decision pages: which frames each option shows, and the plain words under them. */
"use strict";

const both = (d, moment) => (k) => [`${d}-${k}-${moment}-desktop`];
const phone = (d, moment) => (k) => [`${d}-${k}-${moment}-phone`];

PAGES.d7 = {
  title: "Decision 7. The game screen's layout",
  lede: "The screen you spend nearly all your time on. Each option is shown at two moments: a story scene with a picture and four choices, and a fight with the map, the party and Dara's actions. Desktop window above, phone held upright below.",
  short: "The screen you play on, at a story scene and in a fight. Desktop above, phone below.",
  options: [
    { key: "A", name: "A single column", cap: "Simple and familiar. But a fight switches to a different layout, and on a phone long text pushes the choices below the edge." },
    { key: "B", name: "An open book", rec: true, cap: "Picture or map on the left page, words and choices on the right: the same in story and fight. On a phone the choices stay pinned at the bottom." },
    { key: "C", name: "A stage with a dock", cap: "Big picture, big map. Long text scrolls inside a short dock, and the actions are squeezed into a strip." },
  ],
  rows: [
    {
      label: "A story scene, desktop",
      frames: both("d7", "story"),
      note: (k) =>
        ({
          A: "Tidied: the picture is a band, so all four choices fit. Wide empty margins either side.",
          B: "The picture gets a whole page. Shipped paintings are wide, so the tall page crops them to their middle.",
          C: "The biggest picture. This scene's text fits the dock; a long book passage would scroll inside it.",
        })[k],
    },
    {
      label: "A story scene, phone",
      frames: phone("d7", "story"),
      maxH: 600,
      note: (k) =>
        ({
          A: "Everything in one scrolling column. With this much text the last choice is already at the edge.",
          B: "Choices pinned at the bottom, always in reach. The text scrolls in the space left between.",
          C: "Nearly the same as B, with a bigger picture and less room for text.",
        })[k],
    },
    {
      label: "A fight, desktop",
      frames: both("d7", "fight"),
      note: (k) =>
        ({
          A: "Works, but it is a different screen from the story one: the layout jumps when a fight starts.",
          B: "Same two pages as the story: the map takes the left page, the turn the right.",
          C: "The whole map in view. The actions shrink to a strip of buttons without details.",
        })[k],
    },
    {
      label: "A fight, phone",
      frames: phone("d7", "fight"),
      maxH: 600,
      note: (k) =>
        ({
          A: "The actions run on below the map; scrolling down to them pushes the map out of view.",
          B: "The actions in a sheet pulled up from the bottom, half height. Drag it up to see all of them over the map.",
          C: "A fixed dock: six actions and End turn always one tap away, the rest behind 'more'. Hit and damage numbers don't fit.",
        })[k],
    },
  ],
};

PAGES.d13 = {
  title: "Decision 13. The board and the actions in a fight",
  lede: "Dara Wynn's turn, drawn inside the recommended open book. Desktop above; on the phone, the turn's start and then the moment after a tap on a square: the path, Goblin Warrior 1's reach in red, and a Confirm.",
  short: "Dara's turn in a fight. Desktop above; phone at the turn's start, then after a tap on a square.",
  options: [
    { key: "A", name: "Grouped buttons", cap: "Four tidy buttons; few on screen. But a new player can't see what's inside each without opening it." },
    { key: "B", name: "The full list, numbered", rec: true, cap: "Every action in view with its numbers, like story choices. Long: on a phone only the first rows show until the sheet is pulled up." },
    { key: "C", name: "An icon bar under the map", cap: "Compact and game-like. Twelve icons need twelve labels, so the bar wraps or scrolls, and the details move elsewhere." },
  ],
  rows: [
    {
      label: "Desktop",
      frames: (k) => [`d13-${k}-desktop`],
      note: (k) =>
        ({
          A: "The Actions group is open. Spells, the attack and the bonus action stay hidden until opened.",
          B: "Guiding Bolt chosen in the list: the map draws the line to its target.",
          C: "The bar wraps to two rows under the map; the chosen icon's details sit on the right page.",
        })[k],
    },
    {
      label: "Phone, the turn's start",
      frames: (k) => [`d13-${k}-phone`],
      maxH: 600,
      note: (k) =>
        ({
          A: "The most map of the three. Everything is two taps away.",
          B: "Half-height sheet: the spells with their numbers, then the plain actions. Pull up for the rest.",
          C: "One row of icons; the last ones are off the right edge.",
        })[k],
    },
    {
      label: "Phone, after a tap on a square",
      frames: (k) => [`d13-${k}-phone-preview`],
      maxH: 600,
      note: () => "The tap shows the path and the foe's reach; Move confirms. The same in every option.",
    },
  ],
};

PAGES.d10 = {
  title: "Decision 10. Where the journal and the sheets live",
  lede: "Dara Wynn's character sheet opened over the story scene, and the journal's Rolls opened in the middle of the fight. Desktop above, phone below.",
  short: "The character sheet over a scene, and the journal mid-fight. Desktop above, phone below.",
  options: [
    { key: "A", name: "Drawers", rec: true, cap: "Opens over the picture or the map, so the words and choices stay in view. On a phone it is a sheet from below, the usual place." },
    { key: "B", name: "A side rail", cap: "The party's health always in view. Opening a sheet squeezes the book, and on a phone the rail eats the page's width." },
    { key: "C", name: "Pages of the book", cap: "Roomy and very bookish: the sheet gets two whole pages. The story is out of sight while you read it." },
  ],
  rows: [
    { label: "The sheet, desktop", frames: (k) => [`d10-${k}-sheet-desktop`], note: (k) => ({ A: "The drawer covers the left page only. The scene's text and choices stay readable and usable.", B: "The rail's panel pushes the book narrower; the picture and text both shrink.", C: "Ribbons on the book's edge turn to each hero's pages and to the journal." })[k] },
    { label: "The journal mid-fight, desktop", frames: (k) => [`d10-${k}-journal-desktop`], note: (k) => ({ A: "Over the map: the turn's actions stay in view while you check a roll.", B: "The fight still shows, narrower.", C: "The story so far beside the rolls; the fight is a ribbon away." })[k] },
    { label: "The sheet, phone", frames: (k) => [`d10-${k}-sheet-phone`], maxH: 600, note: (k) => ({ A: "A sheet pulled up from the bottom; swipe it down to close.", B: "The rail takes 64 of 400 pixels all the time; its panel then covers nearly everything.", C: "A full screen with a way back. Nearly the same as A on a phone." })[k] },
    { label: "The journal mid-fight, phone", frames: (k) => [`d10-${k}-journal-phone`], maxH: 600, note: (k) => ({ A: "The map dims behind the sheet but stays put.", B: "Same squeeze as the sheet.", C: "The map is gone until you go back." })[k] },
  ],
};

PAGES.d6 = {
  title: "Decision 6. Screen sizes",
  lede: "The same story scene on a desktop window (1280 wide), an upright tablet (800 wide) and an upright phone (400 wide). Only option A uses one drawing for all three.",
  short: "One story scene on desktop, an upright tablet and a phone.",
  options: [
    { key: "A", name: "One layout that scales", cap: "Draw it once and zoom it. Fine on desktop; on a tablet or phone everything shrinks to unreadable." },
    { key: "B", name: "A layout per width", rec: true, cap: "Two pages on desktop, one page on a tablet or phone, each drawn for its size. Three layouts to keep." },
    { key: "C", name: "Full screen first", cap: "On desktop the game fills the screen like a console game. Tablets and phones still need B's layouts." },
  ],
  rows: [
    { label: "Desktop", frames: (k) => [`d6-${k}-desktop`], note: (k) => ({ A: "The page A is drawn for.", B: "The same two pages, in a window of any size; it remembers the last one.", C: "No window: a floating health chip and menu instead of the bar." })[k] },
    { label: "Tablet, upright", frames: (k) => [`d6-${k}-tablet`], maxH: 640, note: (k) => ({ A: "Zoomed to fit the width.", B: "One page: a big picture, larger text, the choices at the bottom. Held sideways it shows two pages.", C: "The same as B." })[k] },
    { label: "Phone, upright", frames: (k) => [`d6-${k}-phone`], maxH: 600, note: (k) => ({ A: "Zoomed to fit the width.", B: "One page, the choices pinned at the bottom (decision 7).", C: "The same as B." })[k] },
  ],
};
