package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.blackbox.Played
import java.nio.file.Files

/** The d6 packs as they ship, read from the repository. */
internal fun theD6Packs() = d6Adventures(repository, listOf(D6_PACKS))

/** What each command of this case shows, played by a black box over the d6 packs with an empty folder of saves. */
internal fun Case.played(): List<Played> {
    val box = blackBox(theD6Packs(), Files.createTempDirectory("saves"))
    return commands.map(box::play)
}

/** The d6 cases of [adventure] the corpus marks for [milestone], each as recorded. */
internal fun casesFor(adventure: String, milestone: String): List<Case> =
    corpus.filter { (pack, of, _, marked) -> pack == "d6" && of == adventure && marked == milestone }.map { Case.of(adventure, it[2]) }
