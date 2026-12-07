package com.yonatankarp.reroll.dnd.monster

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.AbilityScores
import com.yonatankarp.reroll.dnd.action.Attack
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.action.Tactic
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
 * the attack roll had Advantage ([advantageDamage]), as a goblin warrior's 1d4, and the tactics it can take with its
 * Bonus Action ([bonusTactics]), as a goblin's Nimble Escape lets it Disengage.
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
) {
    private val actions: List<Action> = actions.toList()

    val bonusTactics: Set<Tactic> = bonusTactics.toSet()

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

    /** The senses its text prints. */
    fun senses(): Senses = printedSenses(text)

    /** How content names a stat block. */
    @JvmInline
    value class Id(private val id: ContentId) {
        override fun toString(): String = id.toString()
    }

    /** One of its printed actions: what it is called, which its Multiattack sentence names, and the attack it makes. */
    class Action(val name: String, val attack: Attack) {
        init {
            require(name.isNotEmpty()) { "An action has a name" }
        }
    }
}

private const val UNARMORED = 10
