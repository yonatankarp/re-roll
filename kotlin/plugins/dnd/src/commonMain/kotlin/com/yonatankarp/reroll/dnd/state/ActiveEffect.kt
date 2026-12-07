package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.jvm.JvmInline

/**
 * An effect on a creature: what gave it ([source]), who did ([caster]), [what] it does, and how long it [lasts]. A
 * source may leave several effects, and two casters may leave effects from the same source; they end together by their
 * source.
 */
data class ActiveEffect(val source: Source, val caster: ActorId, val what: What, val lasts: Lasts) {
    /** What an effect came from, as a spell, a feature or an action. */
    @JvmInline
    value class Source private constructor(private val name: String) {
        override fun toString(): String = name

        companion object {
            fun parse(name: String): Source? = if (name.isNotBlank()) Source(name) else null

            fun of(name: String): Source = requireNotNull(parse(name)) { "An effect's source has a name" }
        }
    }

    sealed interface What {
        /** The creature has [condition] while the effect lasts. */
        data class Has(val condition: Condition) : What

        /** The effect changes the creature as [modifier] says while it lasts. */
        data class Changes(val modifier: Modifier) : What

        /** The creature took the [tactic], which marks it while the effect lasts. */
        data class Took(val tactic: Tactic) : What

        /** The creature hid with a Stealth total of [stealth], which a Search must reach to find it. */
        data class Hidden(val stealth: Dc) : What
    }

    /**
     * How long an effect lasts: until its caster's next turn starts, until the end of its caster's next turn (which, as
     * that turn starts, becomes until the end of the caster's turn), until something ends it or the fight does, or
     * while its caster keeps Concentration on it. The first three also end when the caster's place in the order is
     * passed over, as a dead creature's is.
     */
    enum class Lasts { UntilCastersNextTurn, UntilCastersNextTurnEnds, UntilCastersTurnEnds, UntilEnded, WhileConcentrating }
}
