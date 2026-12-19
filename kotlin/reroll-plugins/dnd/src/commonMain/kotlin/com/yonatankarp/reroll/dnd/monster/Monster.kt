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
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.dice.DiceExpression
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
        // Every attack a stat block prints costs its action.
        val known = actions.mapIndexed { index, action ->
            KnownAction(KnownAction.Id.Printed(index), action.attack, KnownAction.Cost.Action)
        }
        return Stats(
            abilities = abilities,
            proficiency = proficiency,
            maxHp = hp,
            armorClass = maxOf(armorClass, UNARMORED + abilities[Ability.Dexterity].modifier),
            actions = known,
            multiattack = multiattack,
            routines = multiattackRoutines(
                text, multiattack, known.zip(actions) { action, printed -> action.id to printed.name },
            ),
        )
    }

    /** What it adds to a saving throw of [ability]: the ability's modifier, and its proficiency bonus where it prints the save. */
    fun saveModifier(ability: Ability): Int = abilities[ability].modifier + if (ability in saves) proficiency else 0

    /** Whether it is immune to [condition], so it is never given it. */
    fun immuneTo(condition: Condition): Boolean = condition in conditionImmunities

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

    /** One of its printed actions: what it is called, which its Multiattack sentence names, and the attack it makes. */
    class Action(val name: String, val attack: Attack) {
        init {
            require(name.isNotEmpty()) { "An action has a name" }
        }
    }
}

private const val UNARMORED = 10
