package com.yonatankarp.reroll.dnd.disease

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * A disease as the rules play it: the kinds of creature that catch it ([catchers], any when null) but those of the
 * [immuneSpecies], the save that keeps a creature exposed to it from catching it ([caught], none when it is caught
 * outright), the Long Rests its symptoms take to set in ([onsetRests]), or the dice rolled for them as it is caught
 * ([onsetDice]), its [symptoms], and the save that fights it off after each Long Rest once they have ([fight]), none when
 * nothing but magic ends it.
 */
data class Disease(
    val id: ContentId,
    val catchers: Set<CreatureType>?,
    val immuneSpecies: Set<String>,
    val caught: Save?,
    val onsetRests: Int,
    val symptoms: Symptoms,
    val fight: Fight?,
    val onsetDice: DiceExpression? = null,
) {
    init {
        require(onsetRests >= 0) { "Symptoms set in after 0 Long Rests or more, not $onsetRests" }
    }

    /** A saving throw of [ability] against [dc]. */
    data class Save(val ability: Ability, val dc: Dc)

    /**
     * What sets in with it: [exhaustion] levels, kept until it is cured when it [holdsExhaustion], Blinded until it is
     * cured when [blinded], and, while the creature is Exhausted, half the Hit Points from each Hit Point Die spent when
     * [halfHitDice], no Hit Points back from a Long Rest when it gives [noRestHealing], and no level of Exhaustion off
     * from one when it says to [keepExhaustion], and fits of [laughter] at damage.
     */
    data class Symptoms(
        val exhaustion: Int = 0,
        val blinded: Boolean = false,
        val halfHitDice: Boolean = false,
        val holdsExhaustion: Boolean = false,
        val noRestHealing: Boolean = false,
        val keepExhaustion: Boolean = false,
        val laughter: Laughter? = null,
    ) {
        init {
            require(exhaustion >= 0) { "A disease gives 0 levels of Exhaustion or more, not $exhaustion" }
        }
    }

    /**
     * A fit of laughter: while the creature is Exhausted, damage of any type but [type] gives it [save]; on a failure
     * it takes [damage] of [type] and is Incapacitated, saving again at the end of each of its turns, for a minute at
     * most.
     */
    data class Laughter(val save: Save, val damage: DiceExpression, val type: DamageType)

    /**
     * The saving throw of [save]'s ability against its DC after each Long Rest: a failure gives a level of Exhaustion when
     * it [failExhaustion], a success takes one away when it [successLessens]; it is cured after [cureAt] successes, in
     * a row when it counts a [streak], or once the creature has no Exhaustion left when it [cureAtZero].
     */
    data class Fight(
        val save: Save,
        val failExhaustion: Boolean = false,
        val successLessens: Boolean = false,
        val cureAt: Int? = null,
        val streak: Boolean = false,
        val cureAtZero: Boolean = false,
    ) {
        init {
            require(cureAt == null || cureAt >= 1) { "A disease is cured after 1 success or more, not $cureAt" }
        }
    }
}
