package com.yonatankarp.reroll.yaml.system

import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet

/**
 * What reading one entry or story part has found so far besides its values: each thing wrong with it, each piece not
 * played, and each piece not played that keeps a part of a story from playing, since leaving it off would change what
 * the rules work out for the rest.
 */
class Found {
    val flaws = mutableListOf<Flaw>()
    val notPlayed = mutableListOf<NotPlayedYet>()
    val refusing = mutableListOf<NotPlayedYet>()
}
