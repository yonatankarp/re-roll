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

/** The d6 cases the corpus marks for [milestone], in its order, each as recorded. */
internal fun casesFor(milestone: String): List<Case> =
    corpus.filter { it.pack == "d6" && it.milestone == milestone }.map { Case.of(it.adventure, it.name) }
