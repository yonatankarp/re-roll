# Re-roll art direction

This is the standard every Re-roll screen is designed and judged against. The screens in `screens/` follow it, and every screen's facts come from `FACTS.md`. Sizes are in dp/pt (1 CSS px in the mocks). Contrast figures are computed WCAG 2.x ratios. "HIG" means Apple's Human Interface Guidelines. Where a rule comes from the HIG, the section is named.

The picture to hold in mind is a Player's Handbook lying open on a table. The paper is the interface. Ink, a little gold leaf and oxblood rubrication do all the work. Paintings are printed plates. The leather bar is the book's cover strap.

---

**Facts:** every screen agrees with `FACTS.md`, the one source of truth for game facts: the adventure's shipped text and choices, the cast, HP, AC, levels and the state each screen shows. A mock that needs a fact the sheet lacks adds it there first, then uses it. Shipped text is used word for word; nothing is invented to fill a page.

## 1. Principles

| # | Principle | It rules out |
|---|---|---|
| 1 | **The page is the interface.** Text and choices sit on paper. Chrome appears only where the paper can't carry it: the bar, folios and dialogs. | Cards around information, panels on panels, a toolbar over the page, floating widgets on the story page. |
| 2 | **One focal point per screen.** Each screen names its one leading element (a choice list, a roll, a hero). It alone gets the strongest colour or size. | Several oxblood buttons on a page, stat boxes as loud as the action, "everything bordered". |
| 3 | **Ornament marks structure.** A divider opens a scene. A drop cap opens a scene's prose. A seal means "press this number". A frame means "printed plate". | Dividers under every heading, seals with letters or logos, glows, frames around UI. |
| 4 | **The engine decides, the page shows.** The UI never computes a rule. It displays the engine's numbers and reasons, including disabled reasons. | Client-side maths, hidden UI state, a greyed control with no reason. |
| 5 | **Every input is first-class.** Pointer, touch, keyboard (number keys, arrows, Return, Esc), and screen readers all reach every control. | Hover-only information, right-click-only actions, targets under 48dp, controls without a name or a focus ring. |
| 6 | **Quiet by default, loud on purpose.** Rest state is ink on paper. Colour, motion and sound are reserved for state changes the player must notice: damage, a condition, a turn, a roll. | Gradients and shadows as decoration, motion on every hover, pills for non-urgent facts. |
| 7 | **The same thing looks the same everywhere.** Selection, numbering, buttons, stats and headers have one form each across all screens and both form factors. | Per-screen button variants, three stat shapes, a bar whose items come and go. |

---

## 2. Tokens

### 2.1 Colour: day (default)

| Role | Token | Hex | May be used for | Must not be used for |
|---|---|---|---|---|
| Page | `page` | #EEE5CE (centre #F6EEDB; darkest point under text #E4D4AE) | the book's paper | text-bearing areas darker than #E4D4AE |
| Panel | `panel` | #FBF6E9 | folios, dialogs, chosen-card fills | relying on it alone to separate (1.16:1 vs page; add `border`) |
| Selected band | `band` | #E9DBB8 | inline details, selected rows | buttons |
| Ink | `ink` | #221B12 | body text, focus ring on paper | large fills |
| Muted | `muted` | #5E5240 | secondary text, disabled text | labels that the player must act on |
| Label | `label` | #6B5019 | caps labels, group heads, secondary button borders | fills |
| Accent | `accent` | #58180D | titles, primary fill, selected tile fill, text buttons | body text, condition colour |
| Accent hover / pressed | | #6E2414 / #4A140B | primary hover / pressed | anything else |
| On accent | `on-accent` | #F3DCC5 | text and icons on `accent` | text on paper |
| Danger | `danger` | #8E2A19 | destructive buttons, "Need 10 more gp", damage numbers | primary buttons, decoration |
| Success | `success` | #2F6B22 (chip text #DFE9C8) | success pips, "Hit" for the party, the Saved toast icon | decoration |
| Border | `border` | #86693A | every control and card boundary, empty pips | text |
| Track off | `track-off` | #7D6E52 | toggle-off track, empty slider track | text |
| Gold leaf | `gold` | #C9AD6A | ornament: dividers, frame keylines on leather, medallion rings, bar icons | text on paper (1.73:1), boundaries on paper |
| Brass | `brass` | #9C7A2E | ornament on paper only | any text (3.20:1 on page) |
| Leather | `leather` | #2B1D14 → #22170F (one vertical gradient) | the top bar, the phone bottom bar | page surfaces |
| On leather | `on-leather` | #EEE5CE text, #C9AD6A icons | bar text and icons | |
| On leather, muted | `on-leather-muted` | #A8957A (5.62:1 on leather) | steps not yet reached, unselected bottom-bar items | anything the player must act on now |
| Leather raised / ring | `leather-raised` / `leather-ring` | #3A2819 / #6B5230 | icon-button discs and pill borders on leather | text |
| Table | `table` | #150F0A | the surface the book lies on | anything inside the book |
| Page edge | `page-edge` | #D8C59C | the page-stack line at a page's foot | text, boundaries |
| Focus on dark | `focus-dark` | #E3C77A | focus ring on leather and accent | text on paper |
| HP fill / track | `hp` / `hp-track` | #D9533A / #1A110B | HP bars and rings on leather or map | other meters |
| Ally / foe | `ally` / `foe` | #2B4A6B / #9B2C1A | token rings, with shape (§5.10) | text |
| Scrim | `scrim` | #120C07 at 64% (dialogs), at 40% (folio over page), with a 6px backdrop blur | behind dialogs and folios | tinting art |

**Measured pairs (day):**

| Foreground / background | Ratio | Passes |
|---|---|---|
| ink / page | 13.57 | AA text |
| ink / panel | 15.78 | AA text |
| ink / band | 12.39 | AA text |
| muted / page | 6.07 | AA text |
| muted / #E4D4AE (darkest) | 5.20 | AA text |
| muted / disabled fill #E8DCC0 | 5.60 | AA text |
| label / page | 6.01 | AA text |
| label / panel | 6.98 | AA text |
| label / #E4D4AE | 5.14 | AA text |
| label / band | 5.49 | AA text |
| accent / page | 10.79 | AA text |
| on-accent / accent | 10.22 | AA text |
| on-accent / #6E2414 | 8.23 | AA text |
| danger / page | 6.71 | AA text |
| danger / panel | 7.80 | AA text |
| success / page | 5.15 | AA text |
| #DFE9C8 / success | 5.12 | AA text |
| border / page | 4.09 | 3:1 non-text |
| border / panel | 4.75 | 3:1 non-text |
| border / band | 3.73 | 3:1 non-text |
| track-off / panel | 4.61 | 3:1 non-text |
| hp / hp-track | 4.65 | 3:1 non-text |
| ally / page | 7.29 | 3:1 non-text |
| foe / page | 6.04 | 3:1 non-text |
| on-leather text / leather | 12.99 | AA text |
| gold icons / leather | 7.50 | 3:1 non-text |
| on-leather-muted / leather | 5.62 | AA text |
| focus-dark / leather | 9.87 | 3:1 |
| focus-dark / accent | 8.20 | 3:1 |
| **Failing, kept as ornament only:** gold / page | 1.73 | no |
| **Failing, kept as ornament only:** brass / page | 3.20 | no (text) |

### 2.2 Colour: night ("by candlelight")

Night follows the system appearance by default and can be overridden in Settings (HIG Dark Mode: check contrast in both appearances). Paintings are never inverted or tinted. The leather bar, the cover and every material (§2.6) are unchanged; only the light changes: candlelight, a warmer and brighter pool (`page-centre` #3A2A1D) falling from the same place, and a pale paper fibre instead of the dark one. In code it is one class, `.night`, that overrides the colour tokens; components never branch on it. Night splits `accent` (titles, text) from `fill` (primary, seals, switches, chosen), which day keeps equal, and ornament on paper moves from `brass` to `gold`.

| Role | Hex | Measured |
|---|---|---|
| page | #1E1711 | |
| panel | #2A2119 | vs page 1.12 → panels carry a `card-edge` (#4A3A2A) and lift 1; a control is also known by its seal |
| ink | #EDE3CC | 13.88 page, 12.38 panel |
| muted | #BFAF8F | 8.22 page, 7.33 panel |
| label | #D4B46A | 8.88 page, 7.92 panel |
| accent text (titles) | #E7B08F | 9.28 page, 8.27 panel |
| danger | #E39A80 (always with an icon; close in hue to titles) | 7.76 page, 6.92 panel |
| primary fill | #B8432A | vs page 3.27; vs panel 2.91 → on panels add 1px #E3C77A border |
| on primary | #F8EBD8 | 4.61 on #B8432A |
| selected tile | #5A2116 + 2px #E3C77A border | text #F3DCC5 9.53; border 7.64 |
| border | #9A7F52 | 4.66 page, 4.16 panel |
| focus | #E3C77A | 10.72 page, 9.56 panel |
| success | #6FB257 | 6.90 page, 6.15 panel |
| disabled text | use `muted` #BFAF8F (a dashed border shows the disabled state) | 7.33 panel |

### 2.3 Type

Faces: Nodesto Caps Condensed (titles), Bookinsanity (prose and UI body), Mr Eaves Small Caps (names, event lines, group heads), Scaly Sans and Scaly Sans Caps Bold (UI meta, labels, buttons). These are custom display faces, so the HIG's intent ("make sure custom fonts are legible", "implement accessibility features for custom fonts"; Typography) is met by floors above Apple's minimums, by honouring text scaling, and by keeping display faces out of small sizes.

| Role | Face | Desktop size / line | Phone size / line | Tracking | Use |
|---|---|---|---|---|---|
| Display | Nodesto | 40 / 44 | 32 / 36 | +0.01em | scene or page title, one per page |
| Title | Nodesto | 28 / 32 | 26 / 30 | +0.01em | folio, dialog, creation step |
| Heading | Nodesto | 20 / 24 | 20 / 24 | +0.02em | tile and row names |
| Story | Bookinsanity | 19 / 30 | 17 / 26 | 0 | scene prose |
| Body | Bookinsanity | 17 / 24 | 17 / 24 | 0 | choice text, dialog body, folio text |
| Event | Mr Eaves Small Caps | 17 / 24 | 17 / 24 | +0.02em | outcome lines, actor names, group heads |
| Meta | Scaly Sans | 15 / 20 | 15 / 20 | 0 | stat lines, helper text, log |
| Label | Scaly Sans Caps Bold | 13 / 16 | 13 / 16 | +0.06em | at most one per group; buttons use it at 15 |
| Stat | Nodesto | 28 (focal 32) | 28 | 0 | numbers in stat strips |

**Rules:**
- **Floor 13.** No text under 13, on any platform. HIG Designing for games sets 11pt as the iOS minimum and 10pt on macOS; ours is higher because the faces are condensed.
- **Nodesto floor 20.** Nodesto is never set below 20, and never at more than 6 words per line.
- **No light weights.** HIG Typography: avoid light weights.
- **Italic** Bookinsanity is for scene epigraphs and quoted speech only.
- **Line length:** 45–75 characters for Story. On desktop's 500dp measure at 19px, that's about 70.
- **Text size:** five steps, 85 / 100 / 115 / 130 / 150%, in Settings. On iOS and Android the default step follows the system text size (Dynamic Type, font scale). Every screen must work at 150%:
  - tile grids drop a column;
  - labels wrap rather than truncate (HIG Typography: "keep text truncation to a minimum");
  - icons in rows scale with text;
  - the phone bottom bar shows icons only at 150% (labels move to long-press).

### 2.4 Spacing and grid

**Spacing scale:** 4, 8, 12, 16, 24, 32, 48. Nothing else, except the phone's 20 page margin, which is a layout constant (`phone-margin`), not a gap.

| Use | Value |
|---|---|
| Icon to its label | 8 |
| Inside a tile or row (padding) | 16 |
| Between rows in a list | 8 |
| Between tiles in a grid | 16 |
| Between a heading and its content | 12 |
| Between groups | 32 |
| Page padding, desktop | 48 |
| Page padding, phone | 20 |

**Desktop (reference window 1280×800, minimum 1024×640):**
- Top bar 60 tall. The book is inset 32 left and right, 16 below the bar and 18 from the bottom, with a 12dp leather cover around the pages.
- The spine is always at the horizontal centre.
- Each page is 6 columns with a 16 gutter. At 1280 each page is 596 and the content measure 500.
- Tiles span 2 columns (3 across) or 3 columns (2 across). Never 4 across.
- Below 900 wide the layout switches to the single-page pattern (§6.4) with the desktop bar.

**Phone (reference 393×852):**
- Top inset 59, bottom inset 34 (the home indicator).
- Margins 20; 4 columns with a 12 gutter. Tiles span 2 columns.
- HIG Layout: respect the safe areas.

### 2.5 Radii, borders, elevation

| Token | Value | Use |
|---|---|---|
| radius-s | 4 | tiles, cards, rows, inputs, folios, dialogs, plates |
| radius-pill | 999 | buttons, condition pills, filter chips |
| radius-round | 50% | seals, medallions, icon buttons, tokens |
| border-hair | 1px `border` | list rules, card boundaries |
| card-edge | 1px #D9C59C (night #4A3A2A) | the edge of a choice, a tile, a card or a stat shape: paper's cut edge, not an outline. Hover darkens it to `border`. It is 1.35:1 on page (night 1.63:1) by design: the control is identified by its seal, its text and its lift (WCAG 1.4.11), and every state change (focus, selected, disabled) still meets 3:1 |
| border-control | 1.5px `label` | secondary buttons, steppers |
| border-selected | 2px `accent` (day) / `focus` (night) | selected tiles not filled with accent |

| Elevation | Shadow | Use |
|---|---|---|
| 0 | none | the page, its text, rules, cards of information, plates |
| 1 | three soft layers: 0 1px 1px #4A321A24, 0 2px 4px #4A321A1A, 0 8px 14px −6px #4A321A40 (hover lifts the layers further and adds the glow) | **everything the player can pick on the page, at rest**: choices, tiles, cards, and a selected or dragged map token; also the stat shapes (as a drop shadow, since they are clipped). A lifted slip of paper is how the page says "this is yours to take" |
| 2 | three layers: 0 2px 6px #00000040, 0 14px 30px #00000059, 0 36px 70px #00000073, over the frosted scrim | folio, dialog, popover. The book itself casts a deeper version of this onto the table |

Each elevation is at most three stacked layers, every one at low opacity, so the shadow reads as soft light rather than a drawn line. Pressed drops elevation 1 for the inset, so the slip goes down when touched.

- **Glow:** a warm 18dp `glow` halo (#C9AD6A at 40%; night #E3B86A at 25%) joins the lift on hover and on focus. It is added to the ring and never replaces it.
- **Material shading** (bevels, recesses, embossing, §2.6) is not elevation. It describes how a surface is made, not where it floats.
- **Overlays** blur and dim what is behind them (`backdrop-filter: blur(6px) saturate(.85)` with its `-webkit-` twin, since Tauri on macOS and Linux is WebKit).

### 2.6 Materials and light

Richness comes from material and light, never from adding ornament. Every material has a fixed job; nothing borrows another's.

| Material | Look | Only on |
|---|---|---|
| Gilt | bright gold with a bevel (`gilt-hi` #E2CB8C → `gilt` #B99550 → `gilt-lo` #7C5E28), light from the top left | the plate's moulding, the gilt page edges (fore-edge and foot, 2–3dp), the open bar disc, the selected tile's foil (`foil` #E3C77A) |
| Brass | matte, flat `brass` with a `brass-lo` outer line | dividers, medallion and token rims |
| Tooled leather | the leather gradient with a fine grain; blind tooling is a pressed line (dark, with a light lower lip) | the book cover, the top and bottom bars, the stat-shape rims (`rim-hi` → `rim-lo`) |
| Vellum | `vellum` #FDF9EE fading to `panel` from the top | choices, tiles, cards, the details band, folios and letters |
| Wax | oxblood with one soft highlight (`wax-hi` → `wax` → `wax-lo`), the numeral sunk with a dark under-shadow | seals, and nothing else. Buttons stay flat |
| Paper | `page` with a long-fibre-and-grain tile (`assets/paper.svg`, about 3% visible; night uses `paper-night.svg`, pale fibres) | pages, the phone page, and as grain on the leather |

- **One light.** It falls from above the centre of the spread. Pages lift to `page-centre` under it and fall off toward their outer corners to `page-deep` at most; they curve down into the spine (a `gutter` fold within 10dp, a shade over 56dp, inside the padding so never under text). The table is lit in a soft pool and darkens to `table` at the window's edges. Night keeps the same geometry, warmer.
- **Gloss** is one soft highlight, only on wax and on the HP bar's fill.
- **Embossing:** stat numbers are letterpressed (a 1px light under-edge); foil and seal numerals are struck (a 1px dark under-edge). Never both on one element.
- **Text contrast is measured on the darkest stop beneath it:** seal numerals on `wax` (7.79:1 day; night's wax runs darker than #B8432A, so ≥4.61), foil on oxblood (≥6.6 day, 7.64 night), `muted` on `page-deep` (≥5).
- **The fibre ships as a file,** not a data URI: the app's CSP allows images from `'self'` and `blob:` only. Never put a `filter` on a page, since it would filter the text too.

---

## 3. Ornament and illustration

| Ornament | Meaning | When it may appear | Hard limit |
|---|---|---|---|
| Divider (a brass rule with the drawn fleuron) | a new scene or chapter begins | under the Display title on the story page, the ending page and the shelf's two page titles | 1 per page; never in folios, dialogs, creation steps or lists |
| Drop cap (Nodesto, accent) | the first words of a scene's prose | the first paragraph of a scene with at least 3 lines | 1 per spread; 2 lines tall; the first word joined to the cap with no space; never in captions, dialogs or italics |
| Seal (oxblood wax, Nodesto numeral in `on-accent` struck into it, 32dp; 24 in tiles) | "press this key" (a shortcut; the arrows and Return always work too) | numbered choices: scene choices, tiles in a choice of ≤12, rest options, dialog actions, the fight popover | never letters, logos or decoration; only the number-row keys 1–9, 0, −, = (up to 12), in reading order; − and = are drawn glyphs, not typed |
| Medallion (flat disc, 2px gold ring) | a person | portraits of heroes, party members and turn order | never with a number; placeholder initials allowed until portraits exist |
| Plate (a painting) | "this is what you see" | the left page on desktop; the top of the phone page | one per page |
| Ribbon tab | a section of a folio | folio tabs (Party members, Journal tabs, Settings tabs) | at most 4 per folio; selected = `accent` fill, others `band` |
| Campfire illustration | the rest moment | `rest` only | the only glow in the game |

**Plates (paintings):**
- **Frame:** a framed picture in a fine book: a 9dp gilt moulding (§2.6) with a bevel, light on its top and left outer edges and shade on the inner ones, a dark 1px lip where it meets the painting, a faint inner shadow cast onto the painting's edge, and elevation 1. No mat, no corner fittings, no CSS filters, no sepia; grade the art file itself if it needs warmth.
- **Desktop:** the plate fills the left page's content width (500). It fills the page down to what sits beneath it (the turn order on the story page), up to 70% of the page height, so the left page never ends in blank paper; the painting is cropped from its centre of interest (`object-position`) and never stretched.
- **Phone:** a 16:9 crop, at most 30% of the viewport height, full content width. It scrolls away with the page and never pins.
- **On the fight board:** the map replaces the plate and bleeds to the left page's edges.
- **Every plate has alt text** written by the adventure (the scene's subject in one sentence).

**Texture:** the paper fibre tile of §2.6, about 3% visible: long fibres and a fine grain, irregular, never stripes. The light falloff never darkens text areas past `page-deep` #E4D4AE.

**The book itself:** a real object on a lit table. The pages (paper, §2.6) sit in a 12dp tooled-leather cover with a blind-tooled line 5dp in from its edge. Their fore-edges and foot are gilt. They curve into the spine and fall off toward the corners under the one light. The book casts elevation 2's shadow onto the table.

---

## 4. Iconography

| Property | Value |
|---|---|
| Style | line, single weight |
| Grid | 24×24, with a 2dp live-area margin |
| Stroke | 1.75dp at 24 (scaled with the icon; 1.5 at 20, 2 at 32) |
| Caps and joins | round |
| Corners | 2dp radius on rectangles |
| Fill | none, except state glyphs (check, cross) inside a filled disc |
| Sizes | 16 (inside pills, keycaps, chips and the vitals; stroke 2 units), 20 (inline with meta text), 24 (default), 32 (tiles, way-ins) |
| Colour | `accent` on paper, `gold` on leather, `on-accent` on accent |
| Hit area | always 48×48, whatever the glyph's size |

**Rules:**
- **Drawn, never typed.** Icons are drawn assets in this one family (`icons.svg`); unicode glyphs (✦ ⚒ ♪ ✓ › → ❦) never stand in for one. The divider's fleuron is a drawn, filled ornament (`ornament-fleuron`), the one filled shape besides the state discs.
- **Named after the engine.** Class, species and condition icons use the engine's ids (`class-fighter`, `species-dwarf`, `condition-poisoned`); ability icons keep the shell's names (`fist`, `feather`, `mountain`, `book`, `eye`, `crown`).
- **Named.** Every icon-only control has an accessible name and a tooltip on hover and long-press.
- **Text beats icons.** An icon accompanies text unless space forbids it. The bar's icons are the only unlabelled ones on desktop, and they have tooltips.
- **Scale with text.** Icons scale with the text-size setting (HIG Typography: "increase the size of meaningful interface icons as font size increases").

**Icon set needed:**

| Group | Icons |
|---|---|
| Shell | menu, settings, back, close, search, undo, chevron-right, chevron-down, check, lock, star (suggested), trash, print, document (official sheet), keycap frame |
| Game bar | party, journal, rest (campfire), save (bookmark ribbon, not a floppy disk), map |
| Sound | volume, ambience (wind), music, effects, narration (voice), text size small, text size large |
| Creation | ready hero (two figures), question (quill), build (anvil); the 12 class marks; play styles: up close, from afar, magic, sneaky, helping |
| Fight | melee, ranged, spell, shield/AC, heart/HP, speed (boot), dash, dodge, disengage, help, use item, end turn (hourglass), zoom in, zoom out, fit, move, reach |
| Dice | d4, d6, d8, d10, d12, d20 (each shape doubles as the roll badge) |
| Outcomes | hit, miss, success, failure, death-save success, death-save failure (skull) |
| Conditions | one per condition the engine reports (poisoned, prone, frightened, dying, …) |
| Items | weapon, armour, potion, gear, ammunition, coin (shop header only) |
| Rest | short rest (hourglass), long rest (moon) |

---

## 5. Components

Every interactive component has: a 48×48 minimum hit area, a 2dp focus ring with a 2dp offset (`ink` on paper; `focus-dark` on leather, accent and night), an accessible name, and a keyboard path. Hover never carries information that isn't also on focus and on tap.

### 5.1 Buttons

| Kind | Anatomy | Size | Rest | Hover | Pressed | Disabled | Use |
|---|---|---|---|---|---|---|---|
| Primary | label (Scaly Sans Caps Bold 15, +0.06em), optional leading 20dp icon | h48, padding 0 24, min-w 120, radius-pill | `accent` fill, `on-accent` text | #6E2414 | #4A140B, 1dp down | #E8DCC0 fill, `muted` text, 1.5px dashed `border`, plus a reason line | the page's one next step; max 1 per view (HIG Buttons: one or two prominent); Return takes it |
| Secondary | as primary | h48 | transparent, 1.5px `label` border, `accent` text | 8% `accent` fill | 14% `accent` fill | as primary | alternatives, row actions (Buy, Stow), Cancel |
| Destructive | as secondary | h48 | `danger` border and text | 8% `danger` fill | 14% | | ending, deleting. Never primary (HIG Buttons, Alerts) |
| Text | Scaly Sans 15, `accent` | h48 hit, text only | underline 1px on hover | | | `muted` | Undo, Back, Not now |
| Icon | 24 icon in a circle | 48 (44 visual in the desktop bar) | leather: flat #3A2819 with 1px #6B5230 ring (decorative, 2.23:1; the #C9AD6A icon at 6.46:1 identifies the control); paper: no fill, 1.5px `label` ring | ring `gold` | fill 14% | 40% opacity plus tooltip reason | the bar, map tools, folio close |

Button labels are verbs that name the outcome ("Take the fighter", "Keep playing"), ≤3 words where possible (HIG Alerts: one- or two-word titles). In a row, the safe choice or Cancel goes on the leading side and the action on the trailing side. Only a non-destructive action may be the Return default; a Cancel never is (HIG Alerts).

### 5.2 Choices (the numbered list)

- **Anatomy:** seal (32) · 16 · text (Body 17, optional Meta 15 line) · optional trailing state.
- **Size:** min-h 56, padding 12 16, radius-s, 1px `card-edge`, vellum (§2.6), elevation 1 at rest: a slip of vellum lying on the page. The seal is wax.
- **Keyboard (owner's decision: both):** the arrows move focus and Return picks, always, in every list and grid. The number-row keys (1–9, 0, −, = for 10–12) are a shortcut on top, shown on the seals; they never replace the arrows. A screen with a grid shows a keycap hint for the arrows and Return once ("[←][↑][↓][→] move [↵] choose"); the seals teach the numbers.
- **States:**

| State | Treatment |
|---|---|
| Rest | as anatomy |
| Hover | the lift deepens and the warm glow appears; the edge darkens to `border` |
| Focus | ring, plus the lift and glow of hover |
| Pressed | `band` fill, the lift becomes the pressed inset |
| Disabled | flat (no lift), dashed `border`, `muted` text, a reason in Meta; still focusable, so the reason is read |
| Chosen (for the moment before the page turns) | `accent` fill, `on-accent` text |

- **Never** moves on hover or focus. Only its shadow changes.
- **On phone** the attack Meta goes under the name as a second line, since a trailing Meta collides with the name at 360.
- **Groups:** separated by a 24 gap. A group head (Event style, `label` colour) is added only when the rows don't show their kind themselves; attack rows already do through their trailing Meta ("+4 to hit, 1d6 + 2"), so the story page has no heads.

### 5.3 Tiles (a choice in a grid: class, species, skill, difficulty, hero)

- **Anatomy:** seal 24 sitting on the top-left corner (centred 8 outside it, with a 2dp page-colour ring), if ≤12 in the grid · icon 32 or medallion 40 · Heading 20 · optional Meta 15 (one line).
- **Size:** 2 or 3 grid columns; min-h 64 (icon and name on one line; 80 with a Meta line); padding 16; radius-s; 1px `card-edge`; vellum; elevation 1 at rest, like choices. At limit, a tile drops flat.
- **Selected:** deep oxblood leather (`oxblood-hi` → `selected-fill` → `oxblood-lo`, a gloss line on its top edge) with the name, icon and check struck in gold `foil`, and the hover lift. Night: #5A2116 with a 2dp `focus` border. The same treatment on every screen.
- **Suggested:** a 16dp drawn star after the name, plus "suggested" in the accessible name. One per grid. A tile carries one mark, never both: once the suggested tile is selected, the check replaces the star.
- **At limit** (e.g. 2 of 2 skills): unselected tiles drop to `muted` text and a dashed border, and the counter explains.
- **Details:** open as a folio insert spanning the grid under the selected tile's row: a vellum sheet with a `card-edge` and elevation 1, tucked under the row. A 4dp `fill` rule runs along its top edge under the selected tile's column only, tying the insert to its tile. Nothing nests inside it; 180ms unfold. The step's primary ("Take the fighter") sits at its trailing bottom, with the arrow and Return keycaps leading. On phone, details open in a medium-detent sheet instead.

### 5.4 Cards

A card is used **only** for something the player chooses as a whole: a hero, a way in, a rest option, a save. Information is never carded. Cards are 1px `card-edge`, radius-s, `panel`, elevation 1 (they are picked, like choices), and never nested.

### 5.5 Stat strip (two shapes, both from the sheet)

Stats are printed shapes, never boxes. Each is a vellum shape inside a 2dp tooled-leather rim (§2.6), lifted with elevation 1 as stacked drop shadows on the strip, the number letterpressed, holding a Label (13) above a Stat number (28) and optional Meta (15) below ("of 12", "Save +4").

- **Derived stats** (HP, AC, Speed, Initiative): a cartouche, a rectangle with 10dp clipped corners. HP leads, then AC, then the rest.
- **Abilities:** a heater shield, 96 tall, in a 6-up (desktop) or 3×2 (phone) strip. The modifier is the large number and the score is the small Meta near the point, everywhere.
- The two strips stack 8 apart, cartouches above shields, so the eye reads the sheet's two tiers the way the printed sheet does.

### 5.6 Steppers (point buy)

[−] value [+]. Both buttons are 48 secondary circles. The value is Stat 28 with Meta beneath. Disabled is a dashed ring with a reason in the accessible hint ("No points left"). Keyboard: focus the row, then ←/→ or −/+. Long-press repeats at 120ms after a 400ms delay.

### 5.7 Toggles and segmented controls

- **Switch:** 52×32 track, knob 26.
  - Off: `track-off` track, `panel` knob.
  - On: `accent` track, `panel` knob with a check glyph (state is not colour alone).
  - The **whole row** (min-h 56) is the target. The label and description sit in the row. HIG Toggles: use the switch style in a list row, and make the state difference obvious.
- **Segmented:** 2–4 segments, h48, radius-pill. Selected: `accent` fill. Use it for modes (Standard array / Point buy, Buy / Sell on phone).

### 5.8 Sliders

- Track 4dp: filled `accent`, unfilled `track-off`, flat.
- Thumb 24 visual, 48 hit, `accent` with a 2px `panel` ring.
- Min and max icons at the ends (HIG Sliders).
- The value is always printed ("68%", "Text size: Medium").
- Keyboard: arrows step 5% (volume) or one step (text size).
- Live preview where the result is visible (HIG Sliders: live feedback).

### 5.9 Tabs and ribbons

- **Ribbon tabs** sit at the top of a folio. Each is 48 tall plus a 10dp swallowtail. Selected: `accent` fill, `on-accent` Nodesto 20. Others: `band` fill, `accent` text. Keyboard: ←/→ between ribbons, or Ctrl+Tab.
- **Filter chips** (Rolls: All, Ash, Wren, Foes): h48 hit / 36 visual, radius-pill. Selected: `accent` fill plus a check.

### 5.10 Folios (drawers) and sheets

- **Desktop:** a folio slides from the window's right edge and covers exactly the right page plus the margin, from below the bar to the bottom.
  - Fill `panel`, radius-s on the leading edge, elevation 2.
  - The left page dims under a 40% scrim. The bar stays live, so the player can switch folios; one folio at a time (HIG Sheets).
  - **Header:** Title 28 on the leading side, then ribbons, then the close icon button on the trailing side.
  - **Close:** Esc, the close button, or the same bar icon again.
  - **A folio opened from the bar has ✕; a folio that *is* the pending decision has none** (the shop, a fight turn). There, Esc steps back within it, and the folio's own last step ("Done trading [Esc]", "End turn") closes it. Never both a ✕ and a button that does the same.
- **Phone:** a bottom sheet with a grabber, large detent by default. The token-action sheet uses the medium detent. Swipe down to dismiss (HIG Sheets).
- **Content:** sections separated by 32dp and a Mr Eaves head, with rows on hairlines. No cards inside, except selectable items.

### 5.11 Dialogs ("letters")

- **When:** only for a decision the player didn't deliberately start and can't easily undo (ending early, deleting a save, installing an update). HIG Alerts: don't alert for common, undoable actions.
- **Layout:** centred over the book, max-w 520, padding 32, `panel`, radius-s, elevation 2.
- **Scrim:** 64% over everything, including the bar.
- **Content:** Title 28 (a question or the situation), Body 17 (≤2 sentences), then buttons on one row: Cancel or the safe choice on the leading side as a secondary, the action on the trailing side. A non-destructive action is the primary and the Return default. A destructive action is a destructive secondary, and the dialog then has no Return default.
- **Keys:** Esc = Cancel; Return = the default, when there is one. Number seals 1 and 2 may label the buttons.
- **No ornament:** no seal, no divider, no rotation.

- **Title box:** one rule (`.letter .t-title`): the title keeps its full line box, whatever a page trims elsewhere, so every letter has the same air under its title.
- **Cancel:** every letter's cancel button carries its [Esc] keycap, and Esc takes it.

### 5.12 Toasts and feedback

| Kind | Look | Duration | Use |
|---|---|---|---|
| Confirmation | leather pill at the bar's leading edge (desktop) or above the bottom bar (phone), `on-leather` Meta 15, icon | 2.4s, or until hovered/focused | "Saved", "Bought dagger · 38 gp left [Undo]" |
| Error | the same, with an `hp`-red icon (`danger` is too dark on leather) and a Retry action | stays until dismissed | "Couldn't save. Retry" |
| In-page outcome | an Event line in `accent` above the choices | stays for the scene | "A goblin's blade bites your arm: 3 damage." |
| Condition | a pill in the vitals: drawn 16 icon plus name, `success`/`danger`/`label` fill with `on-success`/`on-accent` text; on the phone bar the icon alone in a 24 disc, named in the vitals' accessible name | while active | Poisoned, Dying, Blessed |

Toasts are announced to screen readers as polite live regions (errors as assertive). HIG Feedback: integrate status into the interface, and confirm significant actions.

### 5.13 Map tokens and health rings

- **Token:**
  - **Size:** 48dp at Fit zoom, never under 40 visual. The board zooms rather than shrinking tokens.
  - **Shape:** a medallion (allies, round) or a notched shield base (foes), so allegiance is never colour alone.
  - **Health ring:** 3dp outside the token, `hp` on `hp-track`, clockwise from 12 o'clock, with one soft highlight across its top left like a cut stone.
  - **Rim and face:** a 2dp `brass` rim; the face sits sunk under an inner shadow. Medallions (the hero portrait) use the same brass rim with a `brass-lo` outer line.
  - **Active turn:** a 2dp `gold` outer ring, with a 1.2s slow pulse that is off under reduced motion. A token printed on paper (the turn order under the plate) uses an `accent` ring with a page-colour gap instead, since gold fails on paper.
  - **Dying:** a dashed ring plus the Dying condition icon.
  - **Selected:** elevation 1.
- **Name plate:** Meta 15 on `leather`. It shows on tap, focus and while it's that token's turn; hover adds it but never alone.
- **Input:** tap a token to open its actions (popover on desktop, medium sheet on phone). Drag to move, along a lit path with its cost. Keyboard: Tab cycles tokens, the arrows move the cursor by one square, Return acts.

### 5.14 Top bar and phone bottom bar

- **Desktop bar:** 60 tall, tooled leather (§2.6) with a stitched line 5dp above its gilt hairline and a soft shadow onto the book. Icon buttons are recessed leather discs (an inner shadow and a light lower lip); the one whose folio is open is a gilt disc. Three states only:

| State | Leading | Centre | Trailing |
|---|---|---|---|
| Shelf | logo | — | Menu |
| Creation | back | the step track: the seven steps in Event; done steps are links with a gold check, the current one `on-leather` with a gold dot, later ones `on-leather-muted` with an open ring | Menu |
| Creation, before a class is chosen (ways in, the quiz, ready heroes) | back | the same seven steps, all `on-leather-muted` with open rings and **no current step**: none has been entered. They stay in place (creation items never vanish), aren't links, and carry `aria-disabled` with the tooltip "Choose a way in first" | Menu |
| Game | vitals pill (medallion, name, HP bar + number, AC, conditions) | — | Rest, Party, Journal, Save, Menu |

  Settings lives in the Menu, never as its own gear beside it: two buttons that both open "the other things" make the player guess.
  Items never appear or vanish within a state. When unavailable they're disabled, with a tooltip reason (HIG Toolbars, Tab bars).
  The bar's content aligns with the pages' outer edges (44 from the window), not with the window or the cover.
  The track lives in the bar, not on the page: the right page has no height to spare for it once the grid and its details band are open.
  In the shelf state, Back is a text button at the right page's leading foot, and Esc takes it; the shelf bar never grows a back button.
- **Phone bar:** 52 plus the top inset, tooled leather without the stitch (at 52 it would cross the pill). Creation: back, then the step's title (Event) over "Step n of 7" (Meta, `on-leather-muted`) centred, then Menu (`.phone-bar__step`). Shelf: logo, Menu; Back goes in the leading slot, since the page foot holds the pinned action. Game: the hero's vitals pill plus Menu. Nothing else: party members are in the Party tab, never as unlabelled letter tokens in the bar.
- **Phone bottom bar:** 56 plus the bottom inset, leather. **Navigation only** (HIG Tab bars): Story, Party, Journal, Map (shown during a fight; otherwise hidden), More. Labels Scaly Sans 13. The selected item is `gold` with a 2dp top rule. Actions (Rest, Save) live in the scene's choices and in More.

### 5.15 The Party row
- **What:** who travels, as medallions (`.party` > `.party__who`, `.medallion--party` 40dp with its brass rim), each with the name and "14 / 20" as two Meta lines beside it (the HP line `muted`). Centred under the plate, 48 between members.
- **Where:** on every game left page that isn't a fight, as the plate's "what sits beneath" (§3): the story page, the confirm and rest letters, the shop, the ending, and behind every folio. The level-up page puts "The party reaches level 2" in the same slot.
- **Never** map tokens: people are medallions (§3), and turn-order tokens with HP rings belong to the map's tracker only. Phones have no row; the party is in the Party tab.

### 5.16 Rows with a chevron
A row that opens its own choice or detail (`.row-link`): leading icon in `accent`, Body text with an optional Meta line, a trailing 20dp chevron in `label`, on hairlines, min-h 56. Used for level-up members, a creation step's other picks, and a folded step on phone. A row that is the current step takes the `band` fill.

### 5.17 The roll row
One roll in the journal (`.roll-row`): the die and its total (Nodesto 20, letterpressed), what was rolled with the roller's name in Event style and the working as Meta, the outcome word with its icon, and a chevron that opens the working in a `band` strip. The party's good outcome is `success`; a foe's is `accent`. The map's short log uses the same words ("against", names in Event style) and colours.

### 5.18 Picture tiles
A tile led by its painting (`.picture-tile`): adventure covers on the shelf (5:6 art over the name and Meta) and save rows (`--row`, the picture leading; `__art--wide` for 16:9 scene thumbnails). Pictures in tiles are unframed, with only a sunk inner edge: the gilt moulding is for the plate alone. A save list is a list, so its seals sit inline as on choices, never on tile corners.

### 5.19 Locked tiles and the phone's pinned strip
- **Locked tile** (`.tile.is-locked`): something held, not chosen (a skill the background gives). It lies flat on `band`, takes `label` text and a 20dp lock at the top-right, and has no seal. Tiles at limit keep their seal, outlined.
- **Pinned strip** (`.pinned`): the phone's next step in the easy zone, a strip of page with a `card-edge` top and elevation 1, the primary filling it, 16 above the home indicator (`--over-bar`: 16 above the bottom bar).

---

## 6. Layout patterns

### 6.1 The open book (desktop default)
- The left page holds the plate (or the hero card in creation); the right page holds the title, prose and choices.
- **A game left page that isn't a fight:** the plate, then the Party row under it (§5.15). The plate fills down to the row.
- The spine is centred, and the pages are equal.
- The focal element sits on the right page, above the fold at 130% text.

### 6.2 The folio over the book
- The folio covers the right page (§5.10), and the left page stays visible and dimmed for context.
- Opening a folio never loses the scene's state.
- Choices are not reachable while a folio is open; Esc returns.

### 6.3 A dialog over a dimmed page
- The 64% scrim covers the bar and the book. The dialog is centred.
- Focus is trapped in the dialog and returns to the invoking control on close.

### 6.4 The phone's single page
- Bar (with the top inset), then one scrolling page: plate (≤30% height), Display title, prose, choices. Then the bottom bar (with the bottom inset).
- A scene opens at the top, with the painting in view: the player sees where they are before what to do. The page never scrolls by itself.
- When the player scrolls, the plate goes fully away under the bar and the choices come into reach. The scene's text block is at least one screen tall, so the plate never stops as a sliver under the bar. (Mocks: `a-play-phone` is the opening state, `a-play-phone-scrolled` the scrolled one.)

**Thumb reach on a 393×852 phone, one-handed:**

| Zone | Height | Holds |
|---|---|---|
| Easy | bottom third (y > 560) | pinned primary CTA (16 above the inset), the bottom bar, sheet actions |
| Reachable | middle third | choices and tiles |
| Hard | top third | read-only content, the vitals, Menu. Never the primary action |

- Destructive actions are never in the easy zone's default spot; they live inside dialogs.

### 6.5 The fold-out map (fights)
A fight never appears on the story page. When one starts, the book unfolds a map (`fight.css`, which the fight pages link; its rules are part of this system):

- **The sheet:** one map spanning both pages inside the cover (`.book--foldout`, `.sheet`), with the crease where it folded at the spine, the one light falling off toward its corners (over the art, never over UI), and gilt on its fore-edges and foot like the pages.
- **The board:** the map art with overlays placed in grid squares: reachable squares washed with one `ally` outline round the region; a square that gives a foe an Opportunity Attack striped in `foe`, readable without colour; a spell's area outlined in `accent`; the dragged path as ink-red stitches with a dot per square; a dashed ring where the token was picked up; the keyboard cursor as a square ring for empty squares only (a token's focus ring is round, outside its turn ring).
- **Slips:** vellum laid on the map, elevation 1: the turn tracker tucked under the cover's top edge (Round n, then each creature's token, name and HP; the current one on `band`), the short log (the last three rolls, in the journal's words, with "All rolls in the journal"), and the map tools (zoom, fit, the legend, the keys). Text on the map itself (move distance, chance to hit) sits on leather tags like the token name plate.
- **The fight folio:** narrower than a page (`--fight-folio-w`), no scrim, so the board stays live. It is the pending decision, so it has no ✕ (§5.10); a sub-step (choosing a target) has a leading back chevron and Esc steps back. It holds what's left of the turn (action, bonus action, reaction pips; the movement meter: left solid, the drag striped, spent empty), the numbered actions, "End turn" as the last choice row (seal, hourglass icon, 24 above it), and only the keycap hint in its foot. Death saves show their tally as dashed pips filling with `success` and `danger` discs.
- **Tokens and foes** follow §5.13. Every creature on the map is one the encounter ships, named as the engine names it (numbers only for duplicates).
- **Phone:** the map is the page, squares at 48 so a square is the touch target and tokens at their 40 floor; the tracker runs across the top as a strip; the turn sits in a medium sheet with "End turn" pinned in its foot, 16 above the bottom bar; the bottom bar shows Map.

---

## 7. Motion

| Moment | What moves | Duration | Easing | Reduced motion |
|---|---|---|---|---|
| Page turn (new scene) | the right page curls over to the new spread | 360ms | ease-in-out (0.45, 0, 0.55, 1) | 120ms crossfade |
| Map unfolds (a fight starts) | the plate's spread lifts; the map opens out from the spine across both pages, its crease flattening; the tracker and folio slide in after | 480ms, then 240ms | ease-in-out (0.45, 0, 0.55, 1), then ease-out | 160ms crossfade from the spread to the map |
| Map folds away (the fight ends) | the folio and slips leave; the map folds back to the spine and the next scene's spread lies under it | 200ms, then 400ms | ease-in, then ease-in-out | 160ms crossfade |
| Folio open / close | slides from the right edge; scrim fades | 240 / 200ms | ease-out (0.2, 0, 0, 1) / ease-in | 120ms fade |
| Phone sheet | rises from the bottom; follows the drag | 280ms | spring, no overshoot | 120ms fade |
| Dialog | fades and scales from 0.98 | 180ms | ease-out | fade only |
| Inline details | height unfold | 180ms | ease-out | instant |
| Token move | along the path, 1 square per 60ms, max 600ms | | linear between squares, ease-out at the end | jump, with the path drawn for 400ms |
| Damage | the HP ring drains; the number ticks | 400ms | ease-out | instant number change |
| Dice roll | the die tumbles and settles | ≤900ms; skippable on any input | | the result appears with its die shape |
| Toast | slides 8dp and fades in | 160ms in, 200ms out | ease-out | fade |
| Hover / focus | colour and shadow only | 120ms | ease-out | 0ms |

**Never moves:**
- text while it's being read;
- the spine;
- an element on hover or focus (no shifts, no scaling);
- the bar;
- anything on a loop, except the active-turn pulse (off under reduced motion).

HIG Motion: "Add motion purposefully", keep feedback "brief and precise", "make motion optional". Reduced motion follows the system setting and has an in-game override in Settings. No motion is the only carrier of information: every animated change also lands as text in the log.

---

## 8. Voice of on-screen copy

- **Person and tense:** second person, present tense, plain words. The book's prose is the adventure's; the shell's copy is a quiet narrator's aside.
- **No device words:** "choose", "pick", "take", never "click" or "tap" (they're wrong on the other input).
- **Length limits:**
  - Button: ≤3 words, verb first.
  - Title: ≤6 words.
  - Helper line: ≤80 characters, one line.
  - Dialog body: ≤2 sentences.
  - Toast: ≤6 words plus one action.
- **Say what happens:** "Need 10 more gp", not "Too dear". "Ends the adventure", not "Are you sure?".
- **No filler:** a line exists only if it is story, or it changes what the player does next. No taglines, no reassurance repeated elsewhere on screen, no "There's no wrong answer".
- **Rules terms** come from the engine, verbatim and in its spelling (US 2024 rules: Armor Class, Hit Points). Numbers are digits. Dice are written "1d6 + 2".
- **No exclamation marks** outside story text.
- **The shell writes no story.** Scene prose, outcomes and choice labels come from the adventure and the engine as shipped ("Ash takes 3 slashing damage.", "Dodge"); mocks use the same text, never invented flavour.
- **No pronouns for party members.** Heroes are named every time ("Ash’s turn", "Wren is Dying"); the player picks who they are, and the shell doesn't know.

---

## 9. Do and don't

| Don't (the tell) | Do instead |
|---|---|
| A fleuron divider under every heading | One divider per page, under the scene title |
| A drop cap on every page, with a gap after the cap | One per scene; the first word joined; two lines tall |
| Red seals with letters, icons or logos | Seals carry the number-row keys only (1–9, 0, −, =); people get medallions |
| The same cream bordered card for everything | Cards only for things you choose; information sits on paper as rows |
| Cards inside cards | Inline details as a borderless band |
| Pills for "Suggested", "Saved", "Best fit", tags | A drawn star; a toast; a sentence. Pills only for conditions |
| 10–12px tracked caps labels everywhere | One 13px label per group at most; Mr Eaves group heads |
| Gloss and gradients on everything | Gradients only where a material has them (§2.6); gloss only on wax seals; buttons stay flat |
| Stripes, marble or wood grain as paper texture | The paper fibre tile at about 3%, irregular |
| Glows at rest, hard or dark shadows | Three elevation levels of soft stacked layers: what the player can pick lifts 1, what floats lifts 2, the rest lies flat; the glow only on hover and focus |
| Gold everywhere | Gilt only on its four jobs (§2.6); brass for rims; leather for the rest |
| Unicode glyphs as icons or bullets | Drawn icons from one family; plain lists |
| Rotated cards, brackets that don't meet | Square, aligned, on the grid |
| Moving a row 6px to show it's active | A focus ring |
| Several oxblood buttons on one view | One primary; the rest secondary |
| Filler helper lines and taglines | Cut, or say what happens next |
| Equal weight for everything | One focal point per screen, named in the spec |
| Fractional or one-off sizes and radii | The type scale, the spacing scale, three radii |
| Information only on hover | The same on focus and tap |
| Colour alone for state | Colour plus shape, icon or text |

---

## 10. Checklist before a screen ships

1. The focal element is named. `accent` fill appears only on the one primary button, the current selection (selected tile, ribbon or chip) and number seals; nothing else on the view is `accent`-filled.
2. Only the type roles in §2.3 are used. Nothing under 13; Nodesto ≥20.
3. Spacing is on the scale, the grid is respected, and the spine is centred (desktop).
4. Only the three radii and the three elevation levels are used, and each material only on its own jobs (§2.6).
5. Every text pair is ≥4.5:1 and every control boundary ≥3:1, checked in day and night.
6. Every control has a hit area ≥48×48, an accessible name, a visible focus ring and a keyboard path. Choices of ≤12 show number seals.
7. Nothing works only on hover or right-click; every hover reveal also appears on focus and tap.
8. State is never colour alone.
9. Ornament follows §3: at most one divider, at most one drop cap, seals only on numbers, one plate.
10. Icons come from the drawn family, with no unicode stand-ins.
11. Copy follows §8, with no filler line. Rules text comes from the engine. Every fact agrees with `FACTS.md`.
12. Disabled controls show their reason.
13. Destructive actions are never primary, and they're confirmed only when they can't be undone.
14. The phone layout exists. It respects the 59/34 insets, puts the primary in the easy thumb zone, uses sheets for folios, and has a bottom bar for navigation only.
15. It works at 150% text and under reduced motion, and each transition has a reduced-motion fallback.
16. The empty, loading, error and disabled states are mocked where they can occur.
17. The bar is in one of its three states, with nothing added or missing.
