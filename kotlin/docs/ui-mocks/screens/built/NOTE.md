# Built screens

Screens as the Kotlin game draws them, beside the mocks in `../` they were built from. Rendered on Linux, the same
pictures the screenshot tests compare (`reroll-adapters/input/ui-compose/src/jvmTest/screenshots/`).

## U11 printing

Built from `u-print`, `u-print-phone`, `u-print-official` and `u-print-page`. The heroes are the game's own test
heroes, with no book text.

- `print-desktop.png`, `print-phone.png`: the party's drawer at 1280 by 800 and 400 by 860, with Print or save as PDF
  on a desktop and Share or print on a phone (owner decision C5a: a phone goes straight to its share or print sheet).
- `print-official-desktop.png`, `print-official-phone.png`: Fill official sheet beside it, shown only when the official
  form is in the player's content folder (C4b). The mock's "isn't in your content folder" notice is dropped: with the
  button hidden there is nothing to tell.
- `print-failed-desktop.png`: what the drawer says when the sheet could not be printed, its details folded.
- `print-page-1.png`, `print-page-2.png`: Corin Vale's sheet as printed, two pixels to a point on A4, white paper and
  black ink (C3a); a section split across columns goes on under ", continued".
- `print-sample.pdf`, `print-sample-page.png`: the PDF the desktop writes for Ash, an SRD fighter of the tests, and its
  page drawn at 110 dpi, as the player's viewer shows it before they print or save it. The page follows
  `u-print-page`'s layout; its words are also laid invisibly over the picture, so the PDF can be searched and read aloud.
