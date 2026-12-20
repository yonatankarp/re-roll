package com.yonatankarp.reroll.dnd.environment

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.damage.DamageType

/** An environmental effect as the rules play it: the saves that time spent exposed to it asks, if any. */
data class Environment(val exposure: Exposure?)

/**
 * The saving throw of [ability] each living character of the party makes for each hour, or each minute, spent exposed
 * ([every]): against [dc], and [dcStep] more for each one after the first, a failure giving a level of Exhaustion, up to
 * [mostExhaustion] levels. As many as a character's Constitution score pass first with [constitutionGrace], as in
 * Frigid Water, and Resistance or Immunity to [resisted] damage keeps a character from the saves.
 */
data class Exposure(
    val every: Every,
    val ability: Ability,
    val dc: Dc,
    val dcStep: Int = 0,
    val constitutionGrace: Boolean = false,
    val resisted: DamageType? = null,
    val mostExhaustion: Int = MOST_EXHAUSTION,
) {
    init {
        require(dcStep >= 0) { "A DC rises by 0 or more each time, not $dcStep" }
        require(mostExhaustion in 1..MOST_EXHAUSTION) { "Exposure gives 1 to $MOST_EXHAUSTION levels of Exhaustion, not $mostExhaustion" }
    }

    /** How often a save is made. */
    enum class Every { Hour, Minute }

    companion object {
        /** The sixth level of Exhaustion, which kills. */
        const val MOST_EXHAUSTION = 6
    }
}
