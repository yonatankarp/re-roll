package com.yonatankarp.reroll.story.fixtures

import com.yonatankarp.reroll.kernel.system.ActorId
import com.yonatankarp.reroll.kernel.system.SystemResult
import com.yonatankarp.reroll.story.scene.Rules
import com.yonatankarp.reroll.testing.d6.D6State
import com.yonatankarp.reroll.testing.d6.D6System
import com.yonatankarp.reroll.testing.d6.GainLuck
import com.yonatankarp.reroll.testing.d6.HasLuck

/** The d6 fixture system and the state it keeps for one run, as a story is handed them. */
internal class D6Rules(private val state: D6State) : Rules<GainLuck, HasLuck> {
    override fun holds(predicate: HasLuck): Boolean = D6System.holds(predicate, state)

    override fun apply(effect: GainLuck): SystemResult = D6System.applyEffect(effect)
}

/** The d6 system in a run whose player has this much luck, or none on record. */
internal fun d6Rules(luck: Int? = null) =
    D6Rules(D6State(if (luck == null) emptyMap() else mapOf(ActorId.PLAYER to luck)))
