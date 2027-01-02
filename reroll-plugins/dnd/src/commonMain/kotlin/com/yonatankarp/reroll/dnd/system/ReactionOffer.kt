package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.Refusal

/**
 * Whether [reactor] takes one of the [reactions] it may take (at least one) to what [trigger] tells of, or lets it
 * pass. Nothing of the Reaction is spent until it is answered.
 */
data class ReactionOffer(val reactor: ActorId, val trigger: Trigger, val reactions: List<Reaction>) : DndResume {
    init {
        require(reactions.isNotEmpty()) { "A Reaction offer offers at least one Reaction" }
    }

    /** Each Reaction in turn, labelled here by its ids (the view words them by name), then letting it pass. */
    val offered: List<Offering<Answer>>
        get() = reactions.map { Offering(Answer.Take(it), Option(Option.Id(it.key), it.label)) } +
            Offering(Answer.Decline, Option(DECLINE, trigger.letPass))

    val options: List<Option> get() = offered.map { it.option }

    override fun answered(answer: Option.Id): DndFrame =
        when (val taken = offered.find { it.option.id == answer }?.what ?: throw Refusal("Not a Reaction offered: $answer")) {
            is Answer.Take -> DndFrame.React(reactor, taken.reaction, trigger)
            Answer.Decline -> DndFrame.LetPass(reactor, trigger)
        }

    /** Taking a [Take.reaction], or letting the trigger pass. */
    sealed interface Answer {
        data class Take(val reaction: Reaction) : Answer

        data object Decline : Answer
    }

    internal companion object {
        val DECLINE = Option.Id("decline")
    }
}

/** What sets off a Reaction, and the creature whose doing it is, if any ([source]). */
sealed interface Trigger {
    val source: ActorId?

    /** The fallback words for letting it pass. */
    val letPass: String

    /** An attack roll of [total] hitting at [armorClass] (its cover counted), the [hit] dealt next unless it is turned. */
    data class Hit(val hit: DndFrame.ApplyHit, val total: Int, val armorClass: Int) : Trigger {
        override val source: ActorId get() = hit.attacker
        override val letPass: String get() = "Take the hit"
    }

    /** A trigger offered from its own queued frame ([DndFrame.OfferReaction]), before or after what set it off. */
    sealed interface Queued : Trigger

    /** [bearer] taking [amount] damage from [source], which a Reaction may strike back at. */
    data class Damaged(val bearer: ActorId, override val source: ActorId, val amount: Int) : Queued {
        override val letPass: String get() = "Let it pass"
    }

    /**
     * [bearer] hit by [source]'s attack, whose damage is rolled as [parts] in the order they are dealt, before any of the
     * bearer's defences: a Reaction (Uncanny Dodge) may lessen them before the [hit] is dealt with them.
     */
    data class DamageRolled(val bearer: ActorId, override val source: ActorId, val parts: List<Part>, val hit: DndFrame.ApplyHit) : Queued {
        init {
            require(parts.isNotEmpty()) { "Damage rolled has at least one part" }
            require(bearer == hit.target && source == hit.attacker) { "Damage rolled is the hit's, by its attacker on its target" }
        }

        override val letPass: String get() = "Take the damage"

        /** [amount] of damage of [type]. */
        data class Part(val type: DamageType, val amount: Int) {
            init {
                require(amount >= 0) { "A part of damage is not below 0, not $amount" }
            }
        }
    }

    /** [target] targeted by [source]'s [spell], which a Reaction (Shield) may answer before any of it lands. */
    data class Targeted(val target: ActorId, override val source: ActorId, val spell: Spell.Id) : Queued {
        override val letPass: String get() = "Let it pass"
    }
}

/** What a creature does with its Reaction, told apart from the others offered with it by its [key]. */
sealed interface Reaction {
    val key: String

    /** The fallback words for taking it. */
    val label: String

    /**
     * Casting [spell] with a [slot] of that level.
     * shortcut: lowest slot only, upgrade when a Reaction spell's upcast matters.
     */
    data class Cast(val spell: Spell.Id, val slot: Spell.Level) : Reaction {
        override val key: String get() = "cast:$spell"
        override val label: String get() = "Cast $spell (level ${slot.value} slot)"
    }

    /** Using [feature], as Second Chance's making a foe roll again. */
    data class Feature(val feature: com.yonatankarp.reroll.dnd.feature.Feature.Id) : Reaction {
        override val key: String get() = "feature:$feature"
        override val label: String get() = "Use $feature"
    }
}
