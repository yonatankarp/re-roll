# Fonts

The files in `../../font/` are Bookinsanity, Mr Eaves Small Caps, Nodesto Caps Condensed, Scaly Sans and Scaly Sans
Caps: Solbera's recreations of the fifth edition book fonts, with fixes by Ryrok, Ners and LUCASTUCIOUS. They come
from [jonathonf/solbera-dnd-fonts](https://github.com/jonathonf/solbera-dnd-fonts), renamed so that Compose resources
can name them, and are licensed under [CC BY-SA 4.0](LICENSE).

All but `mr_eaves_small_caps.otf` were modified on 2026-12-11: each OS/2 table sets fsSelection bit 7
(USE_TYPO_METRICS), where that bit is defined from version 4. Without the bit Windows lays a font out by its Windows
ascent and descent, which in these fonts differ from the typographic ones other systems use, and nothing else in the
fonts changed:

- `nodesto_caps_condensed.otf`, OS/2 version raised from 3 to 4: typographic ascent and descent 1716 and 418, Windows
  1680 and 158, so the drop cap sat a few pixels lower on Windows than on other systems.
- `bookinsanity.otf`, `bookinsanity_bold.otf`, `bookinsanity_italic.otf` and `bookinsanity_bold_italic.otf`, already
  version 4: typographic 782 and 234, Windows 911 and 220 (908 and 218 to 225 in the bold and italic), so a line of body
  text stood about a tenth taller on Windows than on other systems.
- `scaly_sans.otf` and `scaly_sans_bold.otf`, already version 4: typographic 881 and 252 (bold 839 and 240), Windows
  873 and 257 (bold 868 and 252).
- `scaly_sans_caps.otf` (version raised from 2 to 4) and `scaly_sans_caps_bold.otf` (from 3 to 4): typographic 868 and
  200 with a line gap of 80, Windows 868 and 247.

`mr_eaves_small_caps.otf` is unchanged. Its typographic ascent and descent (433 and 195) match neither its Windows
ones (816 and 267) nor the hhea ones other systems use (750 and 170), so the bit would not make Windows agree.

The game credits them in About, which the top bar opens.
