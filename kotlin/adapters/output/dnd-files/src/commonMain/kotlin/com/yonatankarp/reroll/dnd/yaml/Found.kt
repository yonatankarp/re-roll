package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.Flaw

/** What reading one entry has found so far besides its values: each thing wrong with it, and each piece not played. */
internal class Found {
    val flaws = mutableListOf<Flaw>()
    val notPlayed = mutableListOf<NotPlayedYet>()
}
