# Third-party notices

<!-- Written by `./gradlew :reroll-tools:notices:notices`; edit kotlin/reroll-tools/notices, not this file. -->

Re-roll is licensed under the GNU General Public License, version 3 or later (see `LICENSE`). It includes or depends on the following third-party work.

## Bundled or required at runtime

- **Kokoro-82M** voice model and its af_heart voice (Apache-2.0), which spoke the shipped adventures' recorded narration (`plugins/adventures/*/narration`). Source: https://huggingface.co/hexgrad/Kokoro-82M. Each clip is listed under Recorded narration below. Its licence is below: its model card names Apache-2.0, and neither it nor the ONNX build it was run as ships a NOTICE file or names a copyright holder.
- **Solbera's D&D 5e fonts** (CC BY-SA 4.0): Bookinsanity, Mr Eaves Small Caps, Nodesto Caps Condensed, Scaly Sans and Scaly Sans Caps, unchanged from https://github.com/jonathonf/solbera-dnd-fonts, except that the Kotlin game's copies of Bookinsanity, Nodesto Caps Condensed, Scaly Sans and Scaly Sans Caps set OS/2 fsSelection bit 7 (USE_TYPO_METRICS), with the OS/2 version raised to 4 where it was lower, so Windows lays them out as other systems do (modified 2026-12-11). Their licence is below.
- **Art in the shipped adventures**: public-domain paintings from Wikimedia Commons, and icons by Lorc and Delapouite from game-icons.net (CC BY 3.0), resized or drawn onto tokens and a map. Each file is listed under Music, sounds and art below, and a game's About credits its own.
- **Music and sounds**: Kevin MacLeod's music from incompetech.com (CC BY 4.0) and Kenney's audio packs from kenney.nl (CC0 1.0), trimmed and re-encoded. Each file is listed under Music, sounds and art below, and the game's About credits them.
- **System Reference Document 5.2** (CC BY 4.0) by Wizards of the Coast, the basis of `plugins/rules/srd52` and the shipped adventures' rules. See the attribution in that plugin.
- **System Reference Document 5.2.1** (CC BY 4.0), kept as text in `sources/srd52/text` to check `plugins/rules/srd52` against, and shipped in the game as the book library made from it, `plugins/rules/srd52/library`. This work includes material from the System Reference Document 5.2.1 (“SRD 5.2.1”) by Wizards of the Coast LLC, available at https://www.dndbeyond.com/srd. The SRD 5.2.1 is licensed under the Creative Commons Attribution 4.0 International License, available at https://creativecommons.org/licenses/by/4.0/legalcode. Changes: the text was extracted from the PDF with `pdftotext`, one column at a time, and split into files by chapter, so its layout, tables and art are lost (see `sources/srd52/README.md`); for the book library that text was then cut into one Markdown file a heading, with its run-in headings marked, its tables and stat blocks' abilities set as tables rebuilt from the text's runs of cells, and its paragraphs cut by a page or a box made whole.
- **Concentus** (BSD-3-Clause), the Java port of the Opus reference library by Logan Stromberg, after the Xiph.Org Foundation, Skype, CSIRO, Octasic, Jean-Marc Valin, Gregory Maxwell, Koen Vos, Timothy B. Terriberry and Mark Borgerding, vendored unmodified in `kotlin/third-party/concentus` from https://github.com/lostromb/concentus at commit 9edc8dcd3ae9f3fa4793c03ff3caeaec1add42c5; the Kotlin desktop game decodes its sounds with it. Its licence is below.
- **The Kotlin desktop game's Maven libraries**: Compose Multiplatform, the Kotlin standard library, kotlinx, AndroidX and the rest, each with its licence in `kotlin/THIRD_PARTY_LIBRARIES.md`, which `./gradlew :reroll-app:desktop:notices` writes from their POMs and the game's installers carry beside this file. The Apache License 2.0's text, which nearly all of them use, is below.

## Music, sounds and art

Each file's credit, from the `credits.json` beside it (`plugins/adventures/alpha/credits.json`, `plugins/adventures/tale/assets/credits.json`, `kotlin/reroll-adapters/input/ui-compose/src/commonMain/composeResources/files/sounds/credits.json`). CC0 1.0 is at https://creativecommons.org/publicdomain/zero/1.0/, CC BY 3.0 at https://creativecommons.org/licenses/by/3.0/ and CC BY 4.0 at https://creativecommons.org/licenses/by/4.0/, and PD is the public domain.

| File | Title | Author | Licence | Source | Changes |
| --- | --- | --- | --- | --- | --- |
| plugins/adventures/alpha/map.webp | Map | A Drawer | CC-BY-3.0 | https://example.org/map | drawn onto a map |
| plugins/adventures/tale/assets/cover.webp | A Road \| Pines | A Painter | PD | https://example.org/road | resized, WebP |
| plugins/adventures/tale/assets/wind.ogg | Wind | A Recorder | CC0-1.0 | https://example.org/wind |  |
| kotlin/reroll-adapters/input/ui-compose/src/commonMain/composeResources/files/sounds/dice.ogg | Dice | A Sound Maker | CC0-1.0 | https://example.org/dice | trimmed |

## Recorded narration

Each clip the shipped adventures carry in their `narration` folders, read aloud from the adventure's own scene text by the voice model its narration index records, in the voice named. Kokoro-82M was run as the ONNX build onnx-community/Kokoro-82M-v1.0-ONNX; the model and its voices are licensed Apache-2.0, whose text is under Licence texts below and at https://www.apache.org/licenses/LICENSE-2.0.

| File | Voice | Read by | Licence | Source |
| --- | --- | --- | --- | --- |
| plugins/adventures/alpha/narration/af_heart/c3.ogg | af_heart | Kokoro-82M | Apache-2.0 | https://huggingface.co/hexgrad/Kokoro-82M |
| plugins/adventures/tale/narration/af_heart/a1.mp3 | af_heart | Kokoro-82M | Apache-2.0 | https://huggingface.co/hexgrad/Kokoro-82M |
| plugins/adventures/tale/narration/af_heart/a1.ogg | af_heart | Kokoro-82M | Apache-2.0 | https://huggingface.co/hexgrad/Kokoro-82M |
| plugins/adventures/tale/narration/af_heart/index.yaml | af_heart | Kokoro-82M | Apache-2.0 | https://huggingface.co/hexgrad/Kokoro-82M |
| plugins/adventures/tale/narration/bm_george/f2.ogg | bm_george | Kokoro-82M | Apache-2.0 | https://huggingface.co/hexgrad/Kokoro-82M |

## Licence texts

Used by: Solbera's D&D 5e fonts

```text
Copying terms
```

Used by: Solbera's D&D 5e fonts

````text
Font licence
Use ``` with care
````

Used by: Concentus

```text
Ships no licence file. Licensed BSD-3-Clause; the standard text is at https://spdx.org/licenses/.
```

Used by: Kokoro-82M, the Kotlin desktop game's Maven libraries under the Apache License 2.0 (`kotlin/THIRD_PARTY_LIBRARIES.md`)

```text
                                 Apache License
                           Version 2.0, January 2004
```
