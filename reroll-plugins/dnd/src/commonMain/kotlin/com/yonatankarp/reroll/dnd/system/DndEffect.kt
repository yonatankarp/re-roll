package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.disease.Disease
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.shop.Shop
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.system.SystemEffect

/** Something a story can make the D&D rules do. */
sealed interface DndEffect : SystemEffect {
    /** The player's character gains Heroic Inspiration. */
    data object GrantInspiration : DndEffect {
        override val references: List<ContentId> get() = emptyList()
    }

    /**
     * The party finds [gold], and [goldEach] more for each living member, as "150 GP each", and the player's character
     * takes the [items], then chooses what of them to put on.
     */
    class Treasure(val gold: Coins, items: List<ContentId>, val goldEach: Coins = Coins.None) : DndEffect {
        val items: List<ContentId> = items.toList()

        override val references: List<ContentId> get() = items

        override fun equals(other: Any?): Boolean =
            other is Treasure && other.gold == gold && other.items == items && other.goldEach == goldEach

        override fun hashCode(): Int = listOf(gold, items, goldEach).hashCode()

        override fun toString(): String = "Treasure(gold=$gold, items=$items, goldEach=$goldEach)"
    }

    /** The party pays [gold], or all it has when that is less: gate the choice with [DndPredicate.HasGold]. */
    data class SpendGold(val gold: Coins) : DndEffect {
        init {
            require(gold > Coins.None) { "A price is more than nothing" }
        }

        override val references: List<ContentId> get() = emptyList()
    }

    /** The player trades at [shop], buying and selling until leaving. */
    data class VisitShop(val shop: Shop) : DndEffect {
        override val references: List<ContentId> get() = shop.stock.map { it.item }
    }

    /** The party takes a Short Rest: an hour, spending Hit Dice to heal. */
    data object ShortRest : DndEffect {
        override val references: List<ContentId> get() = emptyList()
    }

    /** The party takes a Long Rest: eight hours, and back to full health. */
    data object LongRest : DndEffect {
        override val references: List<ContentId> get() = emptyList()
    }

    /** The [caught] side is caught unaware in the party's next fight, as after a Stealth check. */
    data class Surprise(val caught: Actor.Side) : DndEffect {
        override val references: List<ContentId> get() = emptyList()
    }

    /** The player's character earns [amount] Experience Points, and the party goes up a level for each level it reaches. */
    data class AwardXp(val amount: Int) : DndEffect {
        init {
            require(amount >= 1) { "An award is 1 Experience Point or more, not $amount" }
        }

        override val references: List<ContentId> get() = emptyList()
    }

    /** A milestone: the player's character earns the points that reach its next level, at least 1, as [AwardXp] would. */
    data object LevelUp : DndEffect {
        override val references: List<ContentId> get() = emptyList()
    }

    /** One living companion, picked by the dice, thinks [by] better of the player's choice, or worse when it is below 0. */
    data class Approval(val by: Int) : DndEffect {
        init {
            require(by != 0) { "Approval moves by more or less than 0" }
        }

        override val references: List<ContentId> get() = emptyList()
    }

    /** The player's character drinks the [potion] it carries. */
    data class Drink(val potion: ContentId) : DndEffect {
        override val references: List<ContentId> get() = listOf(potion)
    }

    /**
     * A member of the party, the [caster], casts its [spell] between a scene's choices, as from the player's sheet, as a
     * ritual where [ritual] says, on whom it helps.
     */
    data class CastBetween(val caster: ActorId, val spell: Spell.Id, val ritual: Boolean) : DndEffect {
        override val references: List<ContentId> get() = listOf(spell.content)
    }

    /** The [bearer] puts out the light it holds burning, as from the player's sheet between a scene's choices. */
    data class Douse(val bearer: ActorId) : DndEffect {
        override val references: List<ContentId> get() = emptyList()
    }

    /** The player's character makes [change] to its gear, as from its sheet between a scene's choices. */
    data class ChangeGear(val change: GearChoice.Change) : DndEffect {
        override val references: List<ContentId> get() = listOf(change.item)
    }

    /**
     * A trap's or a hazard's damage outside a fight: [dice] plus [bonus], each hit at least 0, as many [hits] as there
     * are, of [type], rolled once for all it catches ([whom]); each of them makes the [save] first, if there is one.
     */
    data class SceneDamage(
        val dice: DiceExpression,
        val bonus: Int,
        val hits: Hits,
        val type: DamageType,
        val whom: Whom,
        val save: Save?,
    ) : DndEffect {
        override val references: List<ContentId> get() = emptyList()

        /** How many times the dice hit, as a trap's "1d3 darts, 4d6 each". */
        sealed interface Hits {
            /** The number of hits, rolled when it is dice. */
            fun count(dice: Dice): Int

            /** Always [count] hits. */
            data class Fixed(val count: Int) : Hits {
                init {
                    require(count >= 1) { "Damage hits at least once, not $count times" }
                }

                override fun count(dice: Dice): Int = count
            }

            /** As many hits as [count] dice of [sides] sides come to. */
            data class Rolled(val count: Int, val sides: Int) : Hits {
                init {
                    require(count >= 1 && sides >= 1) { "Hits are rolled on dice, not ${count}d$sides" }
                }

                override fun count(dice: Dice): Int = (1..count).sumOf { dice.roll(sides) }
            }
        }

        /**
         * Whom the damage catches: the player's character, set apart or not, or every living character of the party none
         * away from it (every one set apart, unless every living member is, when those apart are the party).
         */
        enum class Whom { Player, Party }

        /** The saving throw of [ability] against [dc] each one caught makes, which takes half the damage or none. */
        data class Save(val ability: Ability, val dc: Dc, val half: Boolean)
    }

    /**
     * The party is in the environmental [effects] from now on, and spends [hours] and [minutes] in them: each effect
     * whose exposure counts hours asks its saves for the hours, and one that counts minutes for the minutes.
     */
    class Environment(effects: List<ContentId>, val hours: Int = 0, val minutes: Int = 0) : DndEffect {
        val effects: List<ContentId> = effects.toList()

        init {
            require(hours >= 0 && minutes >= 0) { "Time in an environment is 0 or more, not $hours hours and $minutes minutes" }
        }

        override val references: List<ContentId> get() = effects

        override fun equals(other: Any?): Boolean =
            other is Environment && other.effects == effects && other.hours == hours && other.minutes == minutes

        override fun hashCode(): Int = listOf(effects, hours, minutes).hashCode()

        override fun toString(): String = "Environment(effects=$effects, hours=$hours, minutes=$minutes)"
    }

    /**
     * The party's living characters, or the player's alone ([who]), are exposed to [disease], with the [save] the source
     * gives, or the disease's own when it gives none.
     */
    data class Contagion(val disease: ContentId, val who: Who, val save: Disease.Save? = null) : DndEffect {
        override val references: List<ContentId> get() = listOf(disease)

        /** Whom an exposure reaches: the player's character, the rest of the party, or all of it. */
        enum class Who {
            Player,
            Companions,
            Party,
            ;

            /** Whether it reaches the party's character [id]. */
            fun reaches(id: ActorId): Boolean = when (this) {
                Player -> id == ActorId.PLAYER
                Companions -> id != ActorId.PLAYER
                Party -> true
            }
        }
    }

    /**
     * The party's living members [who] names are left with [condition] for the party's next fight, each that is not
     * immune to it and fails the [save], if there is one: given by the first creature of the stat block [of] there as
     * it starts, for a condition that has a source, and lasting that whole fight, or [rounds] of it, with the [repeats]
     * save at the end of each of its bearer's turns, if there is one. A condition the rules do not play from a story
     * ([plays] false) is told and leaves nothing.
     */
    data class StoryCondition(
        val condition: Condition,
        val of: Monster.Id? = null,
        val who: Contagion.Who = Contagion.Who.Player,
        val save: Disease.Save? = null,
        val rounds: Int? = null,
        val repeats: ActiveEffect.RepeatedSave? = null,
    ) : DndEffect {
        init {
            require((of != null) == condition.sourced) { "Only a fear or a charm, and each of them, has a source: $condition of $of" }
            require(rounds == null || rounds >= 1) { "A condition lasts a round or more, not $rounds" }
        }

        override val references: List<ContentId> get() = listOfNotNull(of?.content)

        /** Whether the rules play it from a story: not Grappled, Invisible or Deafened. */
        val plays: Boolean get() = condition !in TOLD

        private companion object {

            // Grappled needs a grappler and its escape DC, Invisible would end on nothing, and nothing in a fight reads Deafened.
            val TOLD = setOf(Condition.Grappled, Condition.Invisible, Condition.Deafened)
        }
    }

    /**
     * The party's member [who] is set apart from the rest, as a trap or the story parts it from them: until it rejoins,
     * it is not placed in the party's fights, caught by a scene's damage aimed at the party or resting with the party,
     * unless every living member is set apart, when those apart are the party and none is away from it. Damage aimed at
     * the player's character catches it apart.
     */
    data class SetApart(val who: ActorId) : DndEffect {
        override val references: List<ContentId> get() = emptyList()
    }

    /** The party's member [who], set apart, rejoins the rest. */
    data class Rejoin(val who: ActorId) : DndEffect {
        override val references: List<ContentId> get() = emptyList()
    }

    /** The player's character gains the character [option], as a supernatural gift. */
    data class GrantOption(val option: ContentId) : DndEffect {
        override val references: List<ContentId> get() = listOf(option)
    }
}
