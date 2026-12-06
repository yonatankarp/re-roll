package com.yonatankarp.reroll.story.scene

import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.check.CheckResult
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.kernel.system.SystemResult

/**
 * The run's rule system, as far as a story needs one: something to ask, something to hand an effect to, something
 * to resolve a check and something to start an encounter. Each type parameter is that system's own class, so a
 * story only ever hands it what it made. The kernel's GameSystem answers only when handed its own state, which a
 * story must neither know nor carry, and the dice of the step, so whoever runs the story gives it the system, that
 * state and those dice behind this. What the system says happened and what it wants next are passed on as they
 * came, its own events, frames and decisions as any system's.
 */
interface Rules<in E : SystemEffect, in P : SystemPredicate, in C : Check, in N : Encounter> {
    fun holds(predicate: P): Boolean

    /** What the system makes of [effect]. Like the story, it changes nothing itself. */
    fun apply(effect: E): SystemResult<SystemEvent, SystemFrame, Resume<SystemFrame>>

    /** How [check] comes out, by the system's rules and the [dice]. */
    fun resolve(check: C, dice: Dice): CheckResult<SystemEvent, SystemFrame, Resume<SystemFrame>>

    /** The system takes over until [encounter] has ended, knowing what the adventure has planned for its end. */
    fun start(encounter: N, options: Encounter.Options): SystemResult<SystemEvent, SystemFrame, Resume<SystemFrame>>
}
