package com.yonatankarp.reroll.story.scene

import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.system.RestOption
import com.yonatankarp.reroll.kernel.system.SceneAction
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate

/**
 * The run's rule system, as far as a story needs one: something to ask, something to hand an effect to, something
 * to resolve a check, something to start an encounter, and what it offers between a scene's choices. Each type parameter is that system's own class, so a
 * story only ever hands it what it made. The kernel's GameSystem answers only when handed its own state, which a
 * story must neither know nor carry, and the dice of the step, so whoever runs the story gives it the system, that
 * state and those dice behind this. [X] is what the system made of what it was handed, what it says happened and
 * what it wants next: the story hands it on as it came and never looks inside.
 */
interface Rules<E : SystemEffect, in P : SystemPredicate, in C : Check, in N : Encounter, out X : Any> {
    fun holds(predicate: P): Boolean

    /** What the system makes of [effect]. Like the story, it changes nothing itself. */
    fun apply(effect: E): X

    /** How [check] comes out, by the system's rules and the [dice]. */
    fun resolve(check: C, dice: Dice): Resolved<X>

    /** The system takes over until [encounter] has ended, knowing what the adventure has planned for its end. */
    fun start(encounter: N, options: Encounter.Options): X

    /** The rests the system lets the party take between a scene's choices now; none for a system with no rests. */
    fun rests(): List<RestOption<E>> = emptyList()

    /** What the system lets the player do between a scene's choices now; none for a system that offers nothing of the kind. */
    fun sceneActions(): List<SceneAction<E>> = emptyList()

    /** What the system makes of the story passing into another scene; none when the passing asks nothing of it. */
    fun entered(): X? = null

    /** A check resolved: [outcome] is one of the system's outcome keys, [made] what the system made of the check. */
    class Resolved<out X : Any>(val outcome: Outcomes.Key, val made: X)
}
