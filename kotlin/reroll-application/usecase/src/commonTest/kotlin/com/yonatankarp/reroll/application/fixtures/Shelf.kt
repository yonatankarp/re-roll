package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.content.AdventureCard
import com.yonatankarp.reroll.application.port.output.ContentSource
import com.yonatankarp.reroll.application.port.output.Opened
import com.yonatankarp.reroll.kernel.plugin.PluginId

/**
 * Content held in memory: the [cards] of the adventures on the shelf, in the order they were put there, each opening
 * as [opens] gives it, its roots [outside] never read, and the plugins it [holds], its adventures unless given. It
 * counts how often its list is read and how often it is told to forget what it read, and keeps every adventure asked
 * for, in order.
 */
internal class Shelf(
    private val cards: List<AdventureCard>,
    private val opens: Map<PluginId, Opened>,
    private val outside: List<String> = emptyList(),
    private val holds: Set<PluginId> = cards.map { it.id }.toSet(),
) : ContentSource {
    /** A shelf of [adventures], each titled by its id and opening as it was given. */
    constructor(vararg adventures: Pair<PluginId, Opened>) :
        this(adventures.map { (id) -> aCard(id) }, adventures.toMap())

    var listed = 0
        private set
    var forgotten = 0
        private set
    val opened = mutableListOf<PluginId>()

    override fun adventures(): List<AdventureCard> {
        listed++
        return cards
    }

    override fun open(adventure: PluginId): Opened {
        opened += adventure
        return opens.getValue(adventure)
    }

    override fun plugins(): Set<PluginId> = holds

    override fun rootsOutside(): List<String> = outside

    override fun forget() {
        forgotten++
    }
}

/** The card of [adventure], called [title], with no blurb, levels or cover. */
internal fun aCard(adventure: PluginId, title: String = adventure.value) = AdventureCard(adventure, title, null, null, null)

/** A shelf of the cards of adventures [titled] as given, by their ids, none of which opens. */
internal fun aShelfOfTitles(vararg titled: Pair<String, String>) =
    Shelf(titled.map { (id, title) -> aCard(PluginId.of(id), title) }, emptyMap())
