package com.yonatankarp.reroll.story.fixtures

import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemEvent
import com.yonatankarp.reroll.kernel.system.SystemFrame
import com.yonatankarp.reroll.kernel.system.SystemResult
import com.yonatankarp.reroll.story.scene.Rules

internal data class Toll(val coins: Int) : SystemEffect

internal data class TollPaid(val coins: Int) : SystemEvent

internal enum class Gate : SystemFrame { Raise, Lower }

/**
 * A rule system whose effect asks for frames of its own, which the d6 fixture's never does: paying the toll has the
 * gate raised and then lowered. It answers no predicate, having none.
 */
internal object TollRules : Rules<Toll, Nothing> {
    override fun holds(predicate: Nothing): Boolean = predicate

    override fun apply(effect: Toll) = SystemResult(listOf(TollPaid(effect.coins)), listOf(Gate.Raise, Gate.Lower))
}
