package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.action.Deed
import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.equipment.Weapon
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.jvm.JvmInline

/**
 * An effect on a creature: what gave it ([source]), who did ([caster]), [what] it does, and how long it [lasts]: at most
 * until it [runsOut], ended by any damage the creature takes when it [endsOnDamage], or only by damage its caster or one on
 * its caster's side deals it when it [endsOnCasterSideDamage], by another creature's action when it can be [shaken] off, by the creature's own save at the end of each of its turns when it [repeats] one, which damage
 * that hurts it gives it again, with Advantage, when it [savesOnDamage], and by its own check when it can [escape] it.
 * One its
 * caster keeps [extendable] turn by turn, as Rage, lasts until the end of the caster's next turn and is extended by an
 * attack roll the caster makes against a foe, a save it forces on one, or a Bonus Action it spends on it; it ends early
 * when the caster is Incapacitated or down, or wears Heavy armour. A source may leave several effects, and two casters
 * may leave effects from the same source; they end together by their source. One that [lingers] outlasts the fight, and
 * so does a light burning fuel ([burning]), until its fuel runs out.
 * One that [endsWith] a condition lasts only while the creature has that condition from the same source and caster: a
 * cure that ends that condition ends it too. One the creature's own deeds end ([endedBy]) ends right after the creature
 * does one of them, as Invisibility ends after it makes an attack roll.
 */
data class ActiveEffect(
    val source: Source,
    val caster: ActorId,
    val what: What,
    val lasts: Lasts,
    val runsOut: RunsOut? = null,
    val endsOnDamage: Boolean = false,
    val shaken: Boolean = false,
    val repeats: RepeatedSave? = null,
    val extendable: Boolean = false,
    val savesOnDamage: Boolean = false,
    val escape: Escape? = null,
    val lingers: Lingers? = null,
    val endsWith: Condition? = null,
    val endedBy: Set<Deed> = emptySet(),
    val endsOnCasterSideDamage: Boolean = false,
) {
    init {
        require(!endsOnDamage || !endsOnCasterSideDamage) { "An effect any damage ends is ended by its caster's side's too" }
        require(!savesOnDamage || repeats != null) { "Damage gives a creature its save again only against an effect it saves against" }
        require(endsWith == null || what != What.Has(endsWith)) { "A condition does not end with itself" }
    }

    /**
     * A check with [skill] against [dc] the creature can take its action to make, one for each source and caster: a
     * success ends the source's effects on it.
     */
    data class Escape(val skill: Skill, val dc: Dc)

    /** How long an effect outlasts the fight it began in: null for one that ends with it. */
    sealed interface Lingers {
        /**
         * For [hours] more, counted down by the time that passes; one a foe left on the creature, as a curse, and one
         * left by a friend ends with the fight.
         */
        data class Hours(val hours: Int) : Lingers {
            init {
                require(hours >= 1) { "An effect lingers an hour or more, not $hours" }
            }
        }

        /** Until what gave it is cured, as a disease's symptoms: whoever left it, time does not run it down. */
        data object UntilCured : Lingers

        /**
         * For [hours] more, whoever left it, through every fight, counted down by the time that passes, as Mage Armor's
         * eight hours, cast before a fight or in one.
         */
        data class Lasting(val hours: Int) : Lingers {
            init {
                require(hours >= 1) { "An effect lasts an hour or more, not $hours" }
            }
        }

        /** Until the creature finishes a Long Rest, whoever left it: no hours that pass end it, nor a Short Rest. */
        data object UntilALongRest : Lingers

        /** Whether the time that passes runs it down. */
        val runsDown: Boolean
            get() = when (this) {
                is Hours, is Lasting -> true
                UntilCured, UntilALongRest -> false
            }
    }

    /** The light it sheds, burning fuel, as a lamp held in hand; null for anything else. */
    val burning: Modifier.Lit? get() = (modifier as? Modifier.Lit)?.takeIf { it.fuelLeft != null }

    /** Whether the hours that pass run it down: it lingers for hours, or it is a light burning its fuel. */
    val runsDownByTheHour: Boolean get() = lingers?.runsDown == true || burning != null

    /** What it changes about the creature, when it [What.Changes] it. */
    val modifier: Modifier?
        get() = when (what) {
            is What.Changes -> what.modifier
            is What.Has, is What.Took, is What.Hidden, What.HoldingBreath, What.Suffocated -> null
        }

    /**
     * It runs out as [actor]'s turn in [round] starts, or as it ends when it runs out [atItsTurnEnd], or as any later
     * round starts.
     */
    data class RunsOut(val actor: ActorId, val round: Int, val atItsTurnEnd: Boolean = false) {
        init {
            require(round >= 1) { "A fight's rounds count from 1, not $round" }
        }
    }

    /**
     * A saving throw of [ability] against [dc] the creature makes at the end of each of its turns, one for each source
     * and caster: a success ends the source's effects on it; a failure leaves them, or leaves it [worse] instead, with
     * no more saves.
     */
    data class RepeatedSave(val ability: Ability, val dc: Dc, val worse: Condition? = null)

    /** What an effect came from, as a spell, a feature or an action. */
    @JvmInline
    value class Source private constructor(private val name: String) {
        override fun toString(): String = name

        /**
         * What it came from, read from how its name is written: a tactic or a weapon's mastery by its word, a spell, a
         * feature or a disease by its content (without the use or the free cast its name adds), or nothing the content names.
         */
        val origin: Origin
            get() {
                wordAfter(TACTIC)?.let { return Origin.Tactic(it.substringBefore(PLACE)) }
                wordAfter(MASTERY)?.let { return Origin.Mastery(it) }
                val entry = name.replace(KIND, "").replace(USE, "")
                return ContentId.parse(entry)?.let(Origin::Entry) ?: Origin.Unnamed
            }

        /** Whether casting a spell left it, with a slot or without one. */
        val ofASpell: Boolean get() = name.startsWith(SPELL)

        /** The place of the stat block action that left it, a grapple its hit made or a save it forced; null otherwise. */
        val printedPlace: Int? get() = name.substringAfter(PLACE, "").toIntOrNull()

        /** What its name holds after [kind], when it starts with it and holds more. */
        private fun wordAfter(kind: String): String? = name.removePrefix(kind).takeIf { name.startsWith(kind) && it.isNotEmpty() }

        /** What an effect came from. */
        sealed interface Origin {
            /** A tactic, by its [word], as "help". */
            data class Tactic(val word: String) : Origin

            /** A weapon's mastery, by its [word], as "sap". */
            data class Mastery(val word: String) : Origin

            /** A spell or a feature, by its content [id]. */
            data class Entry(val id: ContentId) : Origin

            /** Nothing the content names. */
            data object Unnamed : Origin
        }

        companion object {
            fun parse(name: String): Source? = if (name.isNotBlank()) Source(name) else null

            fun of(name: String): Source = requireNotNull(parse(name)) { "An effect's source has a name" }

            /** What casting [spell] leaves, cast with a slot or, when [free], without one. */
            fun ofSpell(spell: Spell.Id, free: Boolean = false): Source = of("$SPELL$spell${if (free) FREE else ""}")

            /** What using [feature] in its way at [activation] leaves. */
            fun ofFeature(feature: Feature.Id, activation: Int): Source = of("$FEATURE$feature:$activation")

            /** What taking the tactic [word] names leaves, as "help" or "bonus-dash". */
            fun ofTactic(word: String): Source = of("$TACTIC$word")

            /** What a hit of the stat block action printed at [place] leaves when it grapples, read as the Grapple tactic. */
            fun ofPrintedGrapple(place: Int): Source = of("${TACTIC}grapple$PLACE$place")

            /** What the stat block action printed at [place] leaves when it forces a save: it names no content. */
            fun ofPrinted(place: Int): Source = of("$PRINTED$PLACE$place")

            /** What the symptoms of [disease] leave. */
            fun ofDisease(disease: ContentId): Source = of("$DISEASE$disease")

            /** What the story leaves when it gives a creature [condition] for its next fight: it names no content. */
            fun ofStory(condition: Condition): Source = of("$STORY${condition.name.lowercase()}")

            /** What a hit with a weapon's [mastery] leaves. */
            fun ofMastery(mastery: Weapon.Mastery): Source = of("$MASTERY${mastery.name.lowercase()}")

            private const val SPELL = "spell:"
            private const val FEATURE = "feature:"
            private const val DISEASE = "disease:"
            private const val STORY = "story:"
            private const val FREE = ":free"
            private const val TACTIC = "tactic:"
            private const val MASTERY = "mastery:"
            private const val PRINTED = "printed"
            private const val PLACE = "@"
            private val KIND = Regex("^($SPELL|$FEATURE|$DISEASE|$STORY)")
            private val USE = Regex("(?::\\d+|$FREE)+$")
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

        /** The creature holds its breath underwater until the effect runs out, and then suffocates. */
        data object HoldingBreath : What

        /** The creature gained a level of Exhaustion suffocating, which it loses once it can breathe again. */
        data object Suffocated : What
    }

    /**
     * How long an effect lasts: until its caster's next turn starts, until the end of its caster's next turn (which, as
     * that turn starts, becomes until the end of the caster's turn), until something ends it or the fight does, or
     * while its caster keeps Concentration on it. The first three also end when the caster's place in the order is
     * passed over, as a dead creature's is.
     */
    enum class Lasts { UntilCastersNextTurn, UntilCastersNextTurnEnds, UntilCastersTurnEnds, UntilEnded, WhileConcentrating }
}
