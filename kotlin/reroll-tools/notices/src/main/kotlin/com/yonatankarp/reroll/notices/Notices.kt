package com.yonatankarp.reroll.notices

import java.nio.file.Path

private const val FONTS = "kotlin/reroll-adapters/input/ui-compose/src/commonMain/composeResources/files/fonts"
private const val CONCENTUS = "kotlin/third-party/concentus"
private val BACKTICKS = Regex("`+")
private const val KOKORO = "https://huggingface.co/hexgrad/Kokoro-82M"
private const val APACHE_TEXT = "kotlin/reroll-adapters/input/ui-compose/src/commonMain/composeResources/files/licences/apache-2.0.txt"
private const val APACHE = "Apache-2.0"

// The lines the Apache License 2.0's own text opens with, which a text an Apache-2.0 work carries must have.
private val APACHE_HEADING = Regex("""\A\s*Apache License\s+Version 2\.0, January 2004\b""")

// The licence and source of each voice model a shipped clip may be read by, by the name its index records.
private val NARRATION_MODELS = mapOf("Kokoro-82M" to (APACHE to KOKORO))

/**
 * The third-party notices the game's installers carry ([text]): the work it ships, each bundled file's credit and the
 * licence texts, each text once with every work that carries it, and how many texts there are ([licenceTexts]).
 */
class Notices(val text: String, val licenceTexts: Int)

/**
 * The third-party notices of what the [repository] ships, read from its fonts, Concentus, the Apache License 2.0's text
 * the game's About shows and every `credits.json`. Fails when a work licensed Apache-2.0 carries no Apache License 2.0
 * text.
 */
fun thirdPartyNotices(repository: Path): Notices {
    val fonts = Bundled(
        name = "Solbera's D&D 5e fonts",
        licence = "CC-BY-SA-4.0",
        source = "https://github.com/jonathonf/solbera-dnd-fonts",
        texts = licenceTexts(repository.resolve(FONTS)),
    )
    val concentus = Bundled(
        name = "Concentus",
        licence = "BSD-3-Clause",
        source = "https://github.com/lostromb/concentus",
        texts = licenceTexts(repository.resolve(CONCENTUS)),
    )
    // Kokoro-82M's model card and its ONNX build's name apache-2.0 and ship no licence, NOTICE or copyright file.
    val apache = listOf(licenceText(repository.resolve(APACHE_TEXT)))
    val kokoro = Bundled(name = "Kokoro-82M", licence = APACHE, source = KOKORO, texts = apache)
    val libraries = Bundled(
        name = "the Kotlin desktop game's Maven libraries under the Apache License 2.0 (`kotlin/THIRD_PARTY_LIBRARIES.md`)",
        licence = APACHE,
        source = "kotlin/THIRD_PARTY_LIBRARIES.md",
        texts = apache,
    )
    val works = listOf(fonts, concentus, kokoro, libraries)
    for (work in works.filter { it.licence == APACHE }) {
        check(work.texts.any { APACHE_HEADING.containsMatchIn(it) }) { "${work.name} is licensed $APACHE but carries no Apache License 2.0 text" }
    }
    val files = creditFiles(repository)
    val credits = files.flatMap { creditsIn(repository, it) }
    val users = linkedMapOf<String, List<String>>()
    for (work in works) {
        val own = work.texts.ifEmpty { listOf("Ships no licence file. Licensed ${work.licence}; the standard text is at https://spdx.org/licenses/.") }
        for (text in own) users[text] = users[text].orEmpty() + work.name
    }
    val table = (
        listOf("| File | Title | Author | Licence | Source | Changes |", "| --- | --- | --- | --- | --- | --- |") +
            credits.map { "| ${cell(it.file)} | ${cell(it.title)} | ${cell(it.author)} | ${it.licence} | ${cell(it.source)} | ${cell(it.changes)} |" }
        ).joinToString("\n")
    val clips = (
        listOf("| File | Voice | Read by | Licence | Source |", "| --- | --- | --- | --- | --- |") +
            narrationClips(repository).map { clip ->
                val (licence, source) = NARRATION_MODELS[clip.model] ?: error("${clip.file} was read by ${clip.model}, a model the notices do not credit")
                "| ${cell(clip.file)} | ${cell(clip.voice)} | ${cell(clip.model)} | $licence | $source |"
            }
        ).joinToString("\n")
    val texts = users.entries.joinToString("\n\n") { (text, names) -> "Used by: ${names.joinToString(", ")}\n\n${fenced(text)}" }
    val notices = """
# Third-party notices

<!-- Written by `./gradlew :reroll-tools:notices:notices`; edit kotlin/reroll-tools/notices, not this file. -->

Re-roll is licensed under the GNU General Public License, version 3 or later (see `LICENSE`). It includes or depends on the following third-party work.

## Bundled or required at runtime

- **Kokoro-82M** voice model and its af_heart voice (Apache-2.0), which spoke the shipped adventures' recorded narration (`plugins/adventures/*/narration`). Source: $KOKORO. Each clip is listed under Recorded narration below. Its licence is below: its model card names Apache-2.0, and neither it nor the ONNX build it was run as ships a NOTICE file or names a copyright holder.
- **Solbera's D&D 5e fonts** (CC BY-SA 4.0): Bookinsanity, Mr Eaves Small Caps, Nodesto Caps Condensed, Scaly Sans and Scaly Sans Caps, unchanged from ${fonts.source}, except that the Kotlin game's copies of Bookinsanity, Nodesto Caps Condensed, Scaly Sans and Scaly Sans Caps set OS/2 fsSelection bit 7 (USE_TYPO_METRICS), with the OS/2 version raised to 4 where it was lower, so Windows lays them out as other systems do (modified 2026-12-11). Their licence is below.
- **Art in the shipped adventures**: public-domain paintings from Wikimedia Commons, and icons by Lorc and Delapouite from game-icons.net (CC BY 3.0), resized or drawn onto tokens and a map. Each file is listed under Music, sounds and art below, and a game's About credits its own.
- **Music and sounds**: Kevin MacLeod's music from incompetech.com (CC BY 4.0) and Kenney's audio packs from kenney.nl (CC0 1.0), trimmed and re-encoded. Each file is listed under Music, sounds and art below, and the game's About credits them.
- **System Reference Document 5.2** (CC BY 4.0) by Wizards of the Coast, the basis of `plugins/rules/srd52` and the shipped adventures' rules. See the attribution in that plugin.
- **System Reference Document 5.2.1** (CC BY 4.0), kept as text in `sources/srd52/text` to check `plugins/rules/srd52` against, and shipped in the game as the book library made from it, `plugins/rules/srd52/library`. This work includes material from the System Reference Document 5.2.1 (“SRD 5.2.1”) by Wizards of the Coast LLC, available at https://www.dndbeyond.com/srd. The SRD 5.2.1 is licensed under the Creative Commons Attribution 4.0 International License, available at https://creativecommons.org/licenses/by/4.0/legalcode. Changes: the text was extracted from the PDF with `pdftotext`, one column at a time, and split into files by chapter, so its layout, tables and art are lost (see `sources/srd52/README.md`); for the book library that text was then cut into one Markdown file a heading, with its run-in headings marked, its tables and stat blocks' abilities set as tables rebuilt from the text's runs of cells, and its paragraphs cut by a page or a box made whole.
- **Concentus** (BSD-3-Clause), the Java port of the Opus reference library by Logan Stromberg, after the Xiph.Org Foundation, Skype, CSIRO, Octasic, Jean-Marc Valin, Gregory Maxwell, Koen Vos, Timothy B. Terriberry and Mark Borgerding, vendored unmodified in `kotlin/third-party/concentus` from ${concentus.source} at commit 9edc8dcd3ae9f3fa4793c03ff3caeaec1add42c5; the Kotlin desktop game decodes its sounds with it. Its licence is below.
- **The Kotlin desktop game's Maven libraries**: Compose Multiplatform, the Kotlin standard library, kotlinx, AndroidX and the rest, each with its licence in `kotlin/THIRD_PARTY_LIBRARIES.md`, which `./gradlew :reroll-app:desktop:notices` writes from their POMs and the game's installers carry beside this file. The Apache License 2.0's text, which nearly all of them use, is below.

## Music, sounds and art

Each file's credit, from the `credits.json` beside it (${files.joinToString(", ") { "`$it`" }}). CC0 1.0 is at https://creativecommons.org/publicdomain/zero/1.0/, CC BY 3.0 at https://creativecommons.org/licenses/by/3.0/ and CC BY 4.0 at https://creativecommons.org/licenses/by/4.0/, and PD is the public domain.

$table

## Recorded narration

Each clip the shipped adventures carry in their `narration` folders, read aloud from the adventure's own scene text by the voice model its narration index records, in the voice named. Kokoro-82M was run as the ONNX build onnx-community/Kokoro-82M-v1.0-ONNX; the model and its voices are licensed Apache-2.0, whose text is under Licence texts below and at https://www.apache.org/licenses/LICENSE-2.0.

$clips

## Licence texts

$texts

""".removePrefix("\n").removeSuffix("\n")
    return Notices(notices, users.size)
}

// A table cell's text, its pipes escaped so they do not end the cell.
private fun cell(text: String): String = text.replace("|", "\\|")

// A licence text in a fenced block, its fence longer than any run of backticks inside it.
private fun fenced(text: String): String {
    val longest = (BACKTICKS.findAll(text).map { it.value.length } + 2).max()
    val ticks = "`".repeat(longest + 1)
    return "${ticks}text\n$text\n$ticks"
}
