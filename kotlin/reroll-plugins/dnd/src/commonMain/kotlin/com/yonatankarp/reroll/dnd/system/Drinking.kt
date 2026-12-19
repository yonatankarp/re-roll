package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence

// Drinking a potion: from anywhere in the pack outside a fight, or with the Bonus Action in one, from what is at hand.

/**
 * The player's character drinks [potion], which it carries: the healing is rolled and kept to the Hit Points it has
 * room for, even none, and the potion is used up.
 */
internal fun drunk(potion: ContentId, state: DndState, rulebook: Rulebook, dice: Dice): List<Occurrence<DndEvent>> {
    val player = checkNotNull(state.actors[ActorId.PLAYER]) { "The player has no character" }
    val healing = rulebook.item(potion)?.healing
    require(healing != null && potion in player.inventory.items) { "${player.id.value} has no $potion to drink" }
    return listOf(
        Occurrence.Own(DndEvent.Healed(player.id, player.healedBy(healing, rulebook, dice))),
        Occurrence.Own(DndEvent.ItemUsed(player.id, potion)),
    )
}

/**
 * [drink] taken in a fight: the Bonus Action spent, the healing as outside one but none at all, and nothing rolled,
 * while something stops the drinker regaining Hit Points, and the potion used up either way.
 */
internal fun drunkInFight(
    drink: TurnChoice.Drink,
    state: DndState,
    rulebook: Rulebook,
    dice: Dice,
): List<Occurrence<DndEvent>> {
    val drinker = state.actors.getValue(drink.drinker)
    val healing = checkNotNull(rulebook.itemNamed(drink.potion).healing) { "${drink.potion} heals no one" }
    val healed = if (drinker.cannotHeal) {
        emptyList()
    } else {
        listOf(Occurrence.Own(DndEvent.Healed(drinker.id, drinker.healedBy(healing, rulebook, dice))))
    }
    return listOf(Occurrence.Own(DndEvent.BudgetSpent(drinker.id, Actor.Budget.Part.BonusAction))) + healed +
        Occurrence.Own(DndEvent.ItemUsed(drinker.id, drink.potion))
}

/**
 * The attacks a creature can make on its turn with the potions it can drink and the features it can use among them, as
 * its actions come: each by where the item it is made with first comes in what it has at hand, a throw just after the
 * weapon's own attack, then the features, and the rest, as the Unarmed Strike and spells, after, in the order they were.
 */
internal fun Actor.withDrinks(attacks: List<TurnChoice.Use>, state: DndState, rulebook: Rulebook): List<TurnChoice> {
    val atHand = atHand().distinct()
    val placed = attacks.map { attack ->
        val place = when (val action = attack.action) {
            is KnownAction.Id.Wielded -> atHand.indexOf(action.weapon)
            is KnownAction.Id.Thrown -> atHand.indexOf(action.weapon)
            is KnownAction.Id.Printed, KnownAction.Id.UnarmedStrike, is KnownAction.Id.Cast -> Int.MAX_VALUE
        }
        place to attack
    } + drinks(rulebook).map { atHand.indexOf(it.potion) to it } + featureUses(state, rulebook).map { atHand.size to it }
    return placed.sortedBy { it.first }.map { it.second }
}

/**
 * Whether this creature has a potion at hand, which it could drink with a Bonus Action. At full health it is not
 * offered, but a turn still waits on the choice while one is there.
 */
internal fun Actor.hasPotionAtHand(rulebook: Rulebook): Boolean = potionsAtHand(rulebook).isNotEmpty()

/** The potions it can drink now: with its Bonus Action left, not Incapacitated, and hurt; one choice for each kind. */
private fun Actor.drinks(rulebook: Rulebook): List<TurnChoice.Drink> =
    if (!budget.bonusAction || isIncapacitated || hp >= maxHp(rulebook)) {
        emptyList()
    } else {
        potionsAtHand(rulebook).map { TurnChoice.Drink(id, it, rulebook.itemNamed(it).name) }
    }

private fun Actor.potionsAtHand(rulebook: Rulebook): List<ContentId> =
    atHand().distinct().filter { rulebook.item(it)?.healing != null }

/** What [healing] gives back, rolled: no more than the Hit Points it has room for. */
internal fun Actor.healedBy(healing: Amount, rulebook: Rulebook, dice: Dice): Int =
    minOf(healing.roll(numbers(rulebook), dice, 1), maxOf(0, maxHp(rulebook) - hp))
