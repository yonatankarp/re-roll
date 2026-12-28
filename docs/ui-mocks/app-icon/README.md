# App icon options (#416, design only)

`current.png` is today's icon (a brown d6 five, 512 px). `options.png` shows all three at 1024 (scaled), 128, 32 and 16, on a light and a dark dock; each `<option>-sheet.png` shows one.

- **A · Gilt d20 on leather**: a faceted gold d20 on the leather tile with a gold rim and stitch tooling; the closest to the top bar.
- **B · Wax seal struck with a d20**: a red wax seal with the d20 pressed into it, on a parchment tile with a brass rim; the 16/32 px art keeps only a pale hexagon and a triangle.
- **C · Quill and die on a parchment roundel**: an ink quill crossed with a d6, in a gilt-ringed parchment disc on leather.

Each option has `<option>.svg` (the 1024 master on macOS's grid: an 824 tile at 100,100, corners 185, a drop shadow) and `<option>-small.svg` (full-bleed and simplified, used for 16 and 32). `make.py <out-folder>` draws and renders them all with `rsvg-convert`. Colours come from `look/Scheme.kt` (day scheme): parchment, pageDeep, ink, gilt/giltLight/giltDeep, gold, brass, leather, cover, tooling; B's wax is the scheme's danger red, deepened and lit.

## Where phase 2 wires it

- macOS `.icns`: `reroll-app/desktop/icons/icon.icns` (`nativeDistributions.macOS.iconFile`), built from an iconset (16, 32, 128, 256, 512 at @1x/@2x; 16/32 from the small SVG) with `iconutil -c icns`.
- Windows `.ico`: `reroll-app/desktop/icons/icon.ico` (`windows.iconFile`); 16, 32, 48, 256. No `magick` on this Mac, so the .ico needs a small writer (PNG-in-ICO is a 6-byte header plus 16-byte entries).
- Linux `.png`: `reroll-app/desktop/icons/icon.png` (`linux.iconFile`), 512 today.
- Runtime window/taskbar icon: none set today. `Window(...)` in `reroll-app/desktop/src/jvmMain/kotlin/com/yonatankarp/reroll/desktop/Main.kt` takes `icon = painterResource(...)`; that needs a PNG among the desktop's resources (not in `ui-compose`, which is shared code).
- About: shows no icon today (`ui/frame/About.kt`); adding one there is a UI change with screenshot goldens.

## In place

`inplace.py <icons-folder> <goldens-folder> <out-folder>` draws options A and B in a dock (64 pt), the app switcher (96 pt), a Windows taskbar (24 px), all at 2x, and the game's window at 1x as the goldens are (a 16 px title-bar icon round `shelf-desktop.png`, and a 64 px icon on `about-credits-desktop.png`). The neighbouring apps are placeholder tiles, and the OS chrome is plain stand-ins drawn here.

## B refined (the owner picked B)

`b_refined.py <out-folder>` draws three variants of the wax seal into `b-refined/`. Each has a 1024 master lit from the top left by gradients alone, plus a 32 px and a 16 px mark drawn on the pixel grid. Its sheet `b-variants.png` shows the small marks pixel for pixel. `inplace.py <icons> <goldens> <out> "B1=b1,B2=b2,B3=b3" b-in-place` reruns the in-place scenes for them, without About.

- B1 · Crimson: the d20 pressed in, one spill and a bead.
- B2 · Oxblood: a deeper cut with a steeper die and wall, two spills.
- B3 · Vermilion: the die standing in relief, a wide pool spilling down. Its small marks invert to a pale hexagon.

## B3 cleaned (the owner picked B3)

`b3_clean.py <b-refined-folder> <out-folder>` draws three cleaner takes on B3. Each has an even seal outline with a gentle wave and no drips, one light from the top left, and a symmetric d20 in relief with faces in three flat tones. The tile has more room around the seal and a thin, even gilt edge. The 16 and 32 px marks are B3's, unchanged. The sheet panel is in `b_refined_sheet.py`.

- C1 · Flat: flat fills and one soft shadow under the seal.
- C2 · Between: flat tones, with the rim lit at the top left and shaded at the bottom right, the stamp's wall cut in, and one highlight.
- C3 · Subtle depth: C2 with soft two-tone gradients on the wax and the floor, and a soft highlight.

## d20 takes (game-icons.net)

`d20.py <repository> <out-folder>` draws three takes on game-icons.net's "Dice twenty faces twenty" by Delapouite (CC BY 3.0). The source SVG and its `credits.json` are in `reroll-app/desktop/icons/sources/`. The takes are D1, a vermilion d20 on parchment; D2, a gilt d20 on leather; and D3, a parchment d20 on a vermilion seal. `wire_icons.py <master.svg> <32-mark.svg> <16-mark.svg> <repository>` builds the .icns, .ico, .png and window icons once a take is chosen. Nothing is wired yet.
