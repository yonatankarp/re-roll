package com.yonatankarp.reroll.story.fixtures

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.system.SystemResult
import com.yonatankarp.reroll.story.scene.Rules
import com.yonatankarp.reroll.testing.d6.ChooseCost
import com.yonatankarp.reroll.testing.d6.D6Check
import com.yonatankarp.reroll.testing.d6.D6Encounter
import com.yonatankarp.reroll.testing.d6.D6Frame
import com.yonatankarp.reroll.testing.d6.D6State
import com.yonatankarp.reroll.testing.d6.D6System
import com.yonatankarp.reroll.testing.d6.GainLuck
import com.yonatankarp.reroll.testing.d6.HasLuck
import com.yonatankarp.reroll.testing.d6.LuckChanged

/**
 * The d6 fixture system and the state it keeps for one run, as a story is handed them. The system rolls only for a
 * check, as its TypeScript original does, so an effect and the start of an encounter are handed dice with nothing
 * loaded, which refuse a roll. What the system made of each is its own result, as it gave it.
 */
internal class D6Rules(private val state: D6State) : Rules<GainLuck, HasLuck, D6Check, D6Encounter, D6Made> {
    private val unrolled = LoadedDice()

    override fun holds(predicate: HasLuck): Boolean = D6System.holds(predicate, state)

    override fun apply(effect: GainLuck): D6Made = D6System.applyEffect(effect, state, unrolled)

    override fun resolve(check: D6Check, dice: Dice): Rules.Resolved<D6Made> =
        D6System.resolveCheck(check, state, dice).let { Rules.Resolved(it.outcome, SystemResult(it.events, it.next)) }

    override fun start(encounter: D6Encounter, options: Encounter.Options): D6Made =
        D6System.startEncounter(encounter, options, state, unrolled)
}

/** What the d6 system makes of an effect, a check or the start of an encounter. */
internal typealias D6Made = SystemResult<LuckChanged, D6Frame, ChooseCost>

/** The d6 system in a run whose player has this much luck, or none on record. */
internal fun d6Rules(luck: Int? = null) =
    D6Rules(D6State(if (luck == null) emptyMap() else mapOf(ActorId.PLAYER to luck)))
