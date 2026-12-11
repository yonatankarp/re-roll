# Fonts

The files in `../../font/` are Bookinsanity, Mr Eaves Small Caps, Nodesto Caps Condensed, Scaly Sans and Scaly Sans
Caps: Solbera's recreations of the fifth edition book fonts, with fixes by Ryrok, Ners and LUCASTUCIOUS. They come
from [jonathonf/solbera-dnd-fonts](https://github.com/jonathonf/solbera-dnd-fonts), renamed so that Compose resources
can name them, and are licensed under [CC BY-SA 4.0](LICENSE).

All but one are unchanged. `nodesto_caps_condensed.otf` was modified on 2026-12-11: its OS/2 table sets fsSelection
bit 7 (USE_TYPO_METRICS), with the table's version raised from 3 to 4, where that bit is defined. Its typographic
ascent and descent (1716 and 418) differ from its Windows ones (1680 and 158), and without the bit Windows lays the
font out by the Windows ones, so the drop cap sat a few pixels higher there than on other systems. Nothing else in the
font changed.

The game credits them in About, which the top bar opens.
