package com.yonatankarp.reroll.dnd.monster

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.AbilityScores
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.action.Attack
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.Senses
import com.yonatankarp.reroll.dnd.creature.Stats
import com.yonatankarp.reroll.dnd.damage.Damage
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.Die
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.jvm.JvmInline

/**
 * A stat block: its printed Armor Class, Hit Points, ability scores and proficiency bonus, how many attacks its
 * Multiattack makes, its actions in the order printed, each an attack, its [text] as printed, which its
 * Multiattack sentence and its senses are read from, its printed [initiative], which need not be its Dexterity
 * modifier, its walking [speed] in feet, how it takes damage ([damageResponse]), the dice its hits deal besides when
 * the attack roll had Advantage ([advantageDamage]), as a goblin warrior's 1d4, the tactics it can take with its
 * Bonus Action ([bonusTactics]), as a goblin's Nimble Escape lets it Disengage, and its [creatureType], as a goblin's
 * Fey, or null for a stat block that prints none, the saving throws it is proficient in ([saves]), and the conditions
 * it is immune to ([conditionImmunities]).
 */
class Monster(
    private val armorClass: Int,
    private val hp: Int,
    private val abilities: AbilityScores,
    private val proficiency: Int,
    private val multiattack: Int,
    actions: List<Action>,
    private val text: String?,
    val initiative: Int,
    val speed: Int,
    val damageResponse: DamageResponse,
    val advantageDamage: DiceExpression?,
    bonusTactics: Set<Tactic>,
    val creatureType: CreatureType?,
    saves: Set<Ability> = emptySet(),
    conditionImmunities: Set<Condition> = emptySet(),
) {
    /** Its printed actions, in the order printed. */
    val actions: List<Action> = actions.toList()

    val bonusTactics: Set<Tactic> = bonusTactics.toSet()

    private val saves: Set<Ability> = saves.toSet()

    private val conditionImmunities: Set<Condition> = conditionImmunities.toSet()

    init {
        require(hp >= 1) { "A monster has at least 1 Hit Point, not $hp" }
        require(multiattack >= 1) { "A Multiattack makes at least 1 attack, not $multiattack" }
    }

    /**
     * Its numbers from the stat block alone. The Armor Class is the better of the printed one and 10 plus the
     * Dexterity modifier, since a monster wears no armour the rules know of; each action is known by its place.
     */
    fun stats(): Stats {
        // Every attack a stat block prints costs its action, and one of limited use one of its uses too.
        val known = actions.mapIndexed { index, action ->
            val cost = if (action.uses == null) KnownAction.Cost.Action else KnownAction.Cost.ActionAndUse
            KnownAction(KnownAction.Id.Printed(index), action.attack, cost)
        }
        return Stats(
            abilities = abilities,
            proficiency = proficiency,
            maxHp = hp,
            armorClass = maxOf(armorClass, UNARMORED + abilities[Ability.Dexterity].modifier),
            actions = known,
            multiattack = multiattack,
            // A Multiattack routine is made of the attacks of unlimited use alone.
            routines = multiattackRoutines(
                text, multiattack,
                known.zip(actions).filter { (_, printed) -> printed.uses == null }.map { (action, printed) -> action.id to printed.name },
            ),
        )
    }

    /** What it adds to a saving throw of [ability]: the ability's modifier, and its proficiency bonus where it prints the save. */
    fun saveModifier(ability: Ability): Int = abilities[ability].modifier + if (ability in saves) proficiency else 0

    /** Whether it is immune to [condition], so it is never given it. */
    fun immuneTo(condition: Condition): Boolean = condition in conditionImmunities

    /**
     * Its actions as it knows them at [current] Hit Points: as [stats] gives them, each attack dealing the damage it
     * prints for while the monster is not Bloodied ([Action.unbloodiedDamage]) while it has more than half its Hit
     * Points.
     */
    fun actionsAt(current: Int): List<KnownAction> {
        val bloodied = current * 2 <= hp
        return stats().actions.zip(actions) { known, printed ->
            val unbloodied = printed.unbloodiedDamage
            if (unbloodied == null || bloodied) known else KnownAction(known.id, known.attack.dealing(unbloodied), known.cost)
        }
    }

    /** The senses its text prints. */
    fun senses(): Senses = printedSenses(text)

    /** How content names a stat block. */
    @JvmInline
    value class Id(private val id: ContentId) {
        /** The content entry it names. */
        val content: ContentId get() = id

        override fun toString(): String = id.toString()
    }

    /**
     * The kind of creature a stat block is, with the skill a Study of it checks: Arcana for the magical and the
     * unnatural, Nature for beasts, oozes and plants, Religion for the divine and the dead, and History for the rest.
     */
    enum class CreatureType(val studiedWith: Skill) {
        Aberration(Skill.Arcana),
        Beast(Skill.Nature),
        Celestial(Skill.Religion),
        Construct(Skill.Arcana),
        Dragon(Skill.Arcana),
        Elemental(Skill.Arcana),
        Fey(Skill.Arcana),
        Fiend(Skill.Religion),
        Giant(Skill.History),
        Humanoid(Skill.History),
        Monstrosity(Skill.Arcana),
        Ooze(Skill.Nature),
        Plant(Skill.Nature),
        Undead(Skill.Religion),
    }

    /**
     * One of its printed actions: what it is called, which its Multiattack sentence names, the attack it makes, how
     * often it can be used where that is limited ([uses]; null for an action it can take every turn), and the damage
     * its hits deal in place of the attack's while the monster is not Bloodied, where it prints more then, as a
     * swarm's bites do ([unbloodiedDamage]; null for one that deals the same).
     */
    class Action(val name: String, val attack: Attack, val uses: Uses? = null, unbloodiedDamage: List<Damage>? = null) {
        val unbloodiedDamage: List<Damage>? = unbloodiedDamage?.toList()

        init {
            require(name.isNotEmpty()) { "An action has a name" }
            require(this.unbloodiedDamage == null || this.unbloodiedDamage.isNotEmpty()) {
                "An attack deals at least one kind of damage while its monster is not Bloodied"
            }
        }

        /** How often an action can be used: as many times as its [pool] holds, at [most], before it comes back. */
        sealed interface Uses {
            val pool: Pool
            val most: Int

            /**
             * Once, then again when a d6 rolled at the start of each of the monster's turns shows [least] or more, as
             * "Recharge 5–6" says.
             */
            data class Recharge(override val pool: Pool, val least: Int) : Uses {
                override val most: Int get() = 1

                init {
                    require(least in LOWEST_RECHARGE..Die.D6.sides) { "A recharge comes back on a d6 of 2 to 6, not $least" }
                }
            }

            /** [most] times, back only after a Long Rest. */
            data class PerDay(override val pool: Pool, override val most: Int) : Uses {
                init {
                    require(most >= 1) { "An action used so many times a day is used at least once, not $most" }
                }
            }
        }
    }
}

private const val UNARMORED = 10

private const val LOWEST_RECHARGE = 2
