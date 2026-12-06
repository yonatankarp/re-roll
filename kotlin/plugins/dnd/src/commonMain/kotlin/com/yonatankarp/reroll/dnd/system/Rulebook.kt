package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.equipment.Armor
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * The run's content as the D&D rules read it: the [pregens] the player may choose from, in the order the content lists
 * them, and the armour among its items. Built only by [Rulebook.of].
 */
class Rulebook private constructor(pregens: List<Pregen>, armour: Map<ContentId, Armor>) {
    val pregens: List<Pregen> = pregens.toList()

    private val armour: Map<ContentId, Armor> = armour.toMap()

    /** The armour [item] is, or null when it is no armour. */
    fun armor(item: ContentId): Armor? = armour[item]

    /** Something in the run's content that keeps the rules from playing it. */
    sealed interface Finding {
        /** No pregen to choose: the player could never have a character. */
        data object NoPregen : Finding

        /** Two pregens share [pregen]'s id, so a choice between them can't tell them apart. */
        data class PregenTwice(val pregen: Pregen.Id) : Finding
    }

    sealed interface Result {
        class Built internal constructor(val rulebook: Rulebook) : Result

        /** Never without a finding. */
        class Refused internal constructor(val findings: List<Finding>) : Result
    }

    companion object {
        /** The rulebook, or everything wrong with the content: no pregen, then each pregen id given again, once. */
        fun of(pregens: List<Pregen>, armour: Map<ContentId, Armor>): Result {
            val findings = buildList {
                if (pregens.isEmpty()) add(Finding.NoPregen)
                pregens.groupBy { it.id }.filterValues { it.size > 1 }.keys.forEach { add(Finding.PregenTwice(it)) }
            }
            if (findings.isNotEmpty()) return Result.Refused(findings)
            return Result.Built(Rulebook(pregens, armour))
        }
    }
}
