package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.grid.battlemap.MapObject
import com.yonatankarp.reroll.dnd.grid.ground.Glow
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Option

/** What a creature can do when its turn comes, and the option that picks it. */
sealed interface TurnChoice {
    val option: Option

    /** End the turn, doing nothing more. */
    data object Pass : TurnChoice {
        override val option = Option(Option.Id("pass"), "End your turn")
    }

    /** Roll a Death Saving Throw, all a dying creature does on its turn. */
    data object DeathSave : TurnChoice {
        override val option = Option(Option.Id("deathSave"), "Roll a death saving throw")
    }

    /** Move, with [feetLeft] of this turn's movement still to spend. */
    data class Move(val feetLeft: Int) : TurnChoice {
        override val option get() = Option(Option.Id("move"), "Move ($feetLeft ft left)")
    }

    /** Stand up from Prone, spending [feet] of movement. */
    data class StandUp(val feet: Int) : TurnChoice {
        override val option get() = Option(Option.Id("tactic:stand"), "Stand up ($feet ft of movement)")
    }

    /** Dash with [spending], for [feet] more movement this turn. */
    data class Dash(val feet: Int, val spending: Spending) : TurnChoice {
        override val option
            get() = Option(spending.id(Tactic.Dash), spending.label(Tactic.Dash, "$feet ft more this turn"))
    }

    /** Disengage with [spending]: leaving a foe's reach provokes no Opportunity Attack until the next turn. */
    data class Disengage(val spending: Spending) : TurnChoice {
        override val option
            get() = Option(
                spending.id(Tactic.Disengage),
                spending.label(Tactic.Disengage, "no Opportunity Attacks this turn"),
            )
    }

    /** Dodge with [spending]: attacks against it have Disadvantage until its next turn. */
    data class Dodge(val spending: Spending) : TurnChoice {
        override val option
            get() = Option(
                spending.id(Tactic.Dodge),
                spending.label(Tactic.Dodge, "attacks against you have Disadvantage"),
            )
    }

    /** Hide with [spending]: a Stealth check against DC 15. */
    data class Hide(val spending: Spending) : TurnChoice {
        override val option get() = Option(spending.id(Tactic.Hide), spending.label(Tactic.Hide, "Stealth, DC 15"))
    }

    /** Search for the foes that hid, with a Wisdom (Perception) check. */
    data object Search : TurnChoice {
        override val option = Option(Option.Id("tactic:search"), "Search for hidden foes (Perception)")
    }

    /** Light the [item] it carries, named [name], with a Bonus Action: it burns in hand, shedding [glow]. */
    data class LightUp(val item: ContentId, val name: String, val glow: Glow.Shining) : TurnChoice {
        override val option get() = Option(Option.Id("tactic:light"), "Light your $name (Bonus Action)")

        companion object {
            /** Lighting [item], named and shedding as the [rulebook] has it; null for one it doesn't hold or that sheds no light. */
            fun of(item: ContentId, rulebook: Rulebook): LightUp? =
                rulebook.item(item)?.let { found -> found.sheds?.let { LightUp(item, found.name, it) } }
        }
    }

    /** Put out the light it holds burning, with the Utilize action. */
    data object Douse : TurnChoice {
        override val option = Option(Option.Id("tactic:douse"), "Put out your light (Utilize)")
    }

    /** Study [foe] with a check of [skill], to learn what it is. */
    data class Study(val foe: ActorId, val skill: Skill) : TurnChoice {
        override val option get() = Option(Option.Id("tactic:study|${foe.value}"), "Study ${foe.value} (${skill.name})")
    }

    /** Distract [foe], so that the next attack against it has Advantage. */
    data class HelpAttack(val foe: ActorId) : TurnChoice {
        override val option get() = Option(Option.Id("tactic:help|${foe.value}"), "Help an ally attack ${foe.value}")
    }

    /** Help [ally] with its next check. */
    data class HelpCheck(val ally: ActorId) : TurnChoice {
        override val option get() = Option(Option.Id("tactic:help|${ally.value}"), "Help ${ally.value} with a check")
    }

    /** With its action, shake the [ally] beside it out of what holds it until another creature shakes it off. */
    data class Shake(val ally: ActorId) : TurnChoice {
        override val option get() = Option(Option.Id("tactic:shake|${ally.value}"), "Shake ${ally.value} out of it")
    }

    /**
     * With its action, try to break free of what [caster]'s [source] holds it with: a check with [skill] against [dc],
     * a success ending the source's effects on it.
     */
    data class BreakFree(val caster: ActorId, val source: ActiveEffect.Source, val skill: Skill, val dc: Dc) : TurnChoice {
        override val option
            get() = Option(
                Option.Id("tactic:collect|${caster.value}|$source"),
                "Break free (${skill.ability.name} (${skill.name}), DC ${dc.value})",
            )
    }

    /** Make the dying [ally] Stable with a Wisdom (Medicine) check against DC 10. */
    data class Stabilise(val ally: ActorId) : TurnChoice {
        override val option
            get() = Option(Option.Id("tactic:help|${ally.value}"), "Stabilize ${ally.value} (Medicine, DC 10)")
    }

    /** Pick up the [item] lying at [place] among the weapons thrown in the fight. */
    data class PickUp(val place: Int, val item: ContentId) : TurnChoice {
        override val option get() = Option(Option.Id("pickUp|$place"), "Pick up $item")
    }

    /** Grapple [foe] with an Unarmed Strike: it saves against [dc] or is Grappled. */
    data class Grapple(val foe: ActorId, val dc: Dc) : TurnChoice {
        override val option get() = Option(Option.Id("tactic:grapple|${foe.value}"), "Grapple ${foe.value} (DC ${dc.value})")
    }

    /** Shove [foe] with an Unarmed Strike: it saves against [dc], or falls Prone or is pushed 5 feet away, as [how] says. */
    data class Shove(val foe: ActorId, val how: How, val dc: Dc) : TurnChoice {
        override val option
            get() = Option(Option.Id("tactic:shove|${foe.value}|${how.id}"), "Shove ${foe.value} ${how.words} (DC ${dc.value})")

        enum class How(val id: String, val words: String) {
            Prone("prone", "prone"),
            Away("push", "5 ft away"),
        }
    }

    /**
     * Escape [grappler]'s grapple, left by [source], with Athletics or Acrobatics against [dc]; the grappler is named
     * while it is still [present] in the run.
     */
    data class Escape(val grappler: ActorId, val source: ActiveEffect.Source, val dc: Dc, val present: Boolean) : TurnChoice {
        override val option
            get() = Option(
                Option.Id("tactic:escape|${grappler.value}|$source"),
                "Escape ${if (present) "${grappler.value}'s" else "the"} grapple (Athletics or Acrobatics, DC ${dc.value})",
            )
    }

    /** Attack [target] with the Light weapon of [action] in the other hand, free with [nick] or else the Bonus Action. */
    data class OffHand(val action: KnownAction.Id, val target: ActorId, val looks: Use.Looks, val nick: Boolean) : TurnChoice {
        override val option
            get() = Option(
                Option.Id("tactic:offhand|${target.value}|${action.key}"),
                "Off-hand ${action.key}: ${target.value} (${looks.text})" + if (nick) ", with Nick" else "",
            )
    }

    /** Run from the fight, giving the [attacks] Opportunity Attacks of the foes it leaves the reach of. */
    data class Flee(val attacks: Int) : TurnChoice {
        override val option: Option
            get() {
                val label = when (attacks) {
                    0 -> "Flee the fight"
                    1 -> "Flee the fight (1 opportunity attack)"
                    else -> "Flee the fight ($attacks opportunity attacks)"
                }
                return Option(Option.Id("flee"), label)
            }
    }

    /** [drinker] drinks the [potion] it has at hand, named [name], with its Bonus Action. */
    data class Drink(val drinker: ActorId, val potion: ContentId, val name: String) : TurnChoice {
        override val option get() = Option(Option.Id("item:$potion|${drinker.value}"), "Drink $name")
    }

    /**
     * Read the Spell Scroll [scroll] it has at hand, named [name], casting its spell without a slot as [aim] says, the
     * scroll used up; or cast the spell of a charged item, as a Wand of Magic Missiles, from the [copy] it carries of it
     * (the first, 0, for a scroll), spending a charge.
     */
    data class Read(val scroll: ContentId, val name: String, val aim: Cast.Aim, val copy: Int = 0) : TurnChoice {
        init {
            require(copy >= 0) { "A copy is counted from 0, not $copy" }
        }

        override val option get() = Option(Option.Id("item:$scroll|${aim.id}${if (copy > 0) "|$copy" else ""}"), "Read $name: ${aim.words}")
    }

    /**
     * [user] throws the vial or flask [item] it has at hand, named [name], at the creature [aim] names, with its action,
     * the item used up.
     */
    data class UseItem(val user: ActorId, val item: ContentId, val name: String, val aim: Cast.Aim.At) : TurnChoice {
        override val option get() = Option(Option.Id("item:$item|${aim.id}"), "Use $name: ${aim.words}")
    }

    /**
     * Move the mark of [spell], which the one choosing keeps up with Concentration and which no creature still standing
     * bears, to [target], which [looks] as it does to the one choosing, with its Bonus Action.
     */
    data class MoveMark(val spell: Spell.Id, val target: ActorId, val looks: Use.Looks) : TurnChoice {
        override val option get() = Option(Option.Id("lasting:$spell|${target.value}"), "lasting:$spell: ${target.value} (${looks.text})")
    }

    /**
     * [user] spends its Bonus Action extending what its [feature], named [name], left on it in its way of being used at
     * [activation], which would otherwise end as this turn ends, as a Rage is extended.
     */
    data class Extend(val user: ActorId, val feature: Feature.Id, val activation: Int, val name: String) : TurnChoice {
        override val option get() = Option(Option.Id("extend:$feature:$activation|${user.value}"), "Extend $name")
    }

    /**
     * [user] uses its [feature], named [name], in its way of being used at [activation] among the feature's, where [aim]
     * says: on itself, on one creature, or on several chosen one by one.
     */
    data class UseFeature(
        val user: ActorId,
        val feature: Feature.Id,
        val activation: Int,
        val name: String,
        val aim: Aim = Aim.Itself,
    ) : TurnChoice {
        override val option
            get() = when (aim) {
                Aim.Itself -> Option(Option.Id("feature:$feature:$activation|${user.value}"), name)
                is Aim.At -> Option(Option.Id("feature:$feature:$activation|${aim.id.value}"), "$name: ${aim.id.value} (${aim.looks.text})")
                is Aim.Choose -> Option(Option.Id("feature:$feature:$activation|pick"), "$name: choose up to ${aim.count} targets")
            }

        /** Whom a feature is used on. */
        sealed interface Aim {
            /** The one using it. */
            data object Itself : Aim

            /** The creature [id], which looks as it does to the one choosing. */
            data class At(val id: ActorId, val looks: Use.Looks) : Aim

            /** Up to [count] creatures, chosen one by one. */
            data class Choose(val count: Int) : Aim {
                init {
                    require(count >= 1) { "A feature works on at least one creature, not $count" }
                }
            }
        }
    }

    /** What taking a tactic spends: the turn's action, or its Bonus Action where a feature allows. */
    enum class Spending(val part: Actor.Budget.Part) {
        Action(Actor.Budget.Part.Action),
        BonusAction(Actor.Budget.Part.BonusAction),
        ;

        /** How an option names [tactic] taken with this. */
        internal fun id(tactic: Tactic): Option.Id = Option.Id("tactic:${word(tactic)}")

        /** The word for [tactic] taken with this, which its option and the source of the mark it leaves share. */
        internal fun word(tactic: Tactic): String {
            val name = tactic.name.lowercase()
            return when (this) {
                Action -> name
                BonusAction -> "bonus-$name"
            }
        }

        internal fun label(tactic: Tactic, what: String) = when (this) {
            Action -> "${tactic.name} ($what)"
            BonusAction -> "${tactic.name} as a Bonus Action ($what)"
        }
    }

    /**
     * Make the attack [action] at [target], which [looks] as it does to the one choosing; a levelled spell with the
     * higher [slot] chosen, or else with the lowest slot that will do.
     */
    data class Use(val action: KnownAction.Id, val target: ActorId, val looks: Looks, val slot: Spell.Level? = null) :
        TurnChoice {
        override val option
            get() = Option(
                Option.Id("${action.key}|${target.value}" + slot?.let { "|${it.value}" }.orEmpty()),
                "${action.key}: ${target.value} (${looks.text})" + slot?.let { " (level ${it.value} slot)" }.orEmpty(),
            )

        /** What a choice of target says of its health: a party member's Hit Points, a foe's wounds as they look. */
        sealed interface Looks {
            val text: String

            data class HitPoints(val hp: Int) : Looks {
                override val text get() = "$hp HP"
            }

            data class Hurt(val wounds: Wounds) : Looks {
                override val text get() = wounds.name.lowercase()
            }
        }
    }

    /** Attack the object [thing] on the fight's map with [action]. */
    data class Smash(val action: KnownAction.Id, val thing: MapObject.Id) : TurnChoice {
        override val option get() = Option(Option.Id("smash:${action.key}|$thing"), "Smash $thing with ${action.key}")
    }

    /** Open, shut or force the door [thing] on the fight's map, as [how] says. */
    data class Door(val thing: MapObject.Id, val how: How) : TurnChoice {
        override val option get() = Option(Option.Id("door:${how.id}|$thing"), "${how.name} $thing")

        enum class How(val id: String) { Open("open"), Close("close"), Force("force") }
    }

    /**
     * Cast [spell], cast without an attack roll, as [aim] says; a levelled spell with the higher [slot] chosen, or else
     * with the lowest slot that will do, or, [free], with no slot at all, spending a use of the feature that lets it.
     */
    data class Cast(val spell: Spell.Id, val aim: Aim, val slot: Spell.Level? = null, val free: Boolean = false) : TurnChoice {
        init {
            require(!(free && slot != null)) { "A spell cast without a slot is cast with no higher slot either" }
        }

        /** What its option names casting it by: the name of the source the cast leaves, the spell's own or its free cast's. */
        val key: String get() = ActiveEffect.Source.ofSpell(spell, free).toString()

        override val option
            get() = Option(
                Option.Id("$key|${aim.id}" + slot?.let { "|${it.value}" }.orEmpty()),
                "$key: ${aim.words}" + slot?.let { " (level ${it.value} slot)" }.orEmpty(),
            )

        /** Where a spell goes. */
        sealed interface Aim {
            val id: String
            val words: String

            /** All of it at [target], which [looks] as it does to the one choosing. */
            data class At(val target: ActorId, val looks: Use.Looks) : Aim {
                override val id get() = target.value
                override val words get() = "${target.value} (${looks.text})"
            }

            /** At creatures chosen one by one, as many as it has [targets]. */
            data class Choose(val targets: Spell.Targets) : Aim {
                override val id get() = "pick"
                override val words
                    get() = when (targets) {
                        is Spell.Targets.Darts -> "choose where ${targets.count} go"
                        is Spell.Targets.Creatures -> "choose up to ${targets.count} targets"
                    }
            }

            /**
             * The darts spread at the cast, as the caster chooses them then, by the Hit Points its foes in reach have before
             * any strikes: each at the one nearest to dropping once the darts already sent at it strike at their average.
             */
            data object LowestHitPoints : Aim {
                override val id get() = "all"
                override val words get() = "lowest HP first"
            }

            /** Its area at a square chosen next. */
            data object Area : Aim {
                override val id get() = "aim"
                override val words get() = "aim it"
            }
        }
    }
}

/** How an option names an action: by its kind and what it is made with. */
internal val KnownAction.Id.key: String
    get() = when (this) {
        is KnownAction.Id.Printed -> "monster:$index"
        is KnownAction.Id.Wielded -> "weapon:$weapon"
        is KnownAction.Id.Thrown -> "throw:$weapon"
        KnownAction.Id.UnarmedStrike -> "unarmed-strike"
        is KnownAction.Id.Cast -> "spell:$spell"
    }
