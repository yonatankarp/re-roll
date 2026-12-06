package com.yonatankarp.reroll.story.fixtures

import com.yonatankarp.reroll.kernel.check.CheckResult
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemResult
import com.yonatankarp.reroll.story.scene.Rules
import com.yonatankarp.reroll.testing.d6.D6Check
import com.yonatankarp.reroll.testing.d6.D6Encounter

internal data class Toll(val coins: Int) : SystemEffect

internal data class TollPaid(val coins: Int) : SystemEvent

internal enum class Gate : SystemFrame { Raise, Lower }

/**
 * A rule system whose effect asks for frames of its own and lists two events, which the d6 fixture's never does:
 * paying the toll is an event of its own and then a GM opportunity, and has the gate raised and then lowered. It
 * answers no predicate, having none, and refuses the checks and encounters of the adventures it is tried on, which
 * hand it neither.
 */
internal object TollRules : Rules<Toll, Nothing, D6Check, D6Encounter> {
    override fun holds(predicate: Nothing): Boolean = predicate

    override fun resolve(check: D6Check, dice: Dice): CheckResult<TollPaid> =
        error("The toll resolves no check")

    override fun start(encounter: D6Encounter, options: Encounter.Options): SystemResult<TollPaid> =
        error("The toll starts no encounter")

    override fun apply(effect: Toll) =
        SystemResult(listOf(Occurrence.Own(TollPaid(effect.coins)), GM_OPPORTUNITY), listOf(Gate.Raise, Gate.Lower))
}
