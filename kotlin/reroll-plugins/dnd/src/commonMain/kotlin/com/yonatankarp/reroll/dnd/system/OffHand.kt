package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.equipment.Weapon
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.fog.knownBy
import com.yonatankarp.reroll.dnd.sight.feetBetween
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.content.ContentId

// The extra attack with a Light weapon in the other hand, after an attack with a Light weapon.


private val OFF_HAND_USED = Actor.TurnMark.of("offhand")

private val NICK_USED = Actor.TurnMark.of("mastery:nick")

/** The weapon behind [action], if it is one a character wields or throws. */
private fun weaponOf(action: KnownAction.Id, rulebook: Rulebook): Weapon? = when (action) {
    is KnownAction.Id.Wielded -> rulebook.weapon(action.weapon)
    is KnownAction.Id.Thrown -> rulebook.weapon(action.weapon)
    is KnownAction.Id.Printed, KnownAction.Id.UnarmedStrike, is KnownAction.Id.Cast -> null
}

/** The item [action] wields in hand; null for any other action. */
private fun wielded(action: KnownAction.Id): ContentId? = when (action) {
    is KnownAction.Id.Wielded -> action.weapon
    is KnownAction.Id.Thrown, is KnownAction.Id.Printed, KnownAction.Id.UnarmedStrike, is KnownAction.Id.Cast -> null
}

/** What [this] creature's attack with [action] marks on its turn: that it attacked with a Light weapon, if it did. */
internal fun Actor.lightAttackMarks(action: KnownAction.Id, rulebook: Rulebook): List<DndEvent> =
    if (weaponOf(action, rulebook)?.properties?.contains(Weapon.Property.Light) == true) {
        listOf(DndEvent.OncePerTurnUsed(id, Actor.TurnMark.LightAttack(action)))
    } else {
        emptyList()
    }

/**
 * The off-hand attacks [this] creature may make: once it attacked with a Light weapon this turn and has made no off-hand
 * attack, an attack with each Light melee weapon it knows (another than the one it attacked with, or a second of the
 * same at hand) at each foe still standing in its reach, in the order. It costs the Bonus Action, or nothing once a turn
 * with a weapon whose Nick it has mastered.
 */
internal fun Actor.offHandAttacks(state: DndState, rulebook: Rulebook): List<TurnChoice> {
    val used = usedThisTurn.mapNotNull { it.lightAttack }
    if (used.isEmpty() || OFF_HAND_USED in usedThisTurn) return emptyList()
    val known = state.knownBy(side, rulebook)
    val foes = state.combat?.order.orEmpty().map(state.actors::getValue).filter { it.side != side && !it.isDown && known(it) }
    return knownActions(rulebook).flatMap { known ->
        val action = known.id
        val weapon = weaponOf(action, rulebook)
        val reach = known.attack.range
        if (weapon == null || !reach.isMelee || Weapon.Property.Light !in weapon.properties) return@flatMap emptyList()
        val another = used.any { it != action } || atHand().count { it == wielded(action) } > 1
        val nick = masteryOf(action, rulebook) == Weapon.Mastery.Nick && NICK_USED !in usedThisTurn
        if (!another || (!nick && !budget.bonusAction)) return@flatMap emptyList()
        foes.filter { state.feetBetween(this, it) <= reach.feet }
            .map { TurnChoice.OffHand(action, it.id, it.looks(rulebook), nick) }
    }
}

/**
 * [attacker]'s off-hand attack with [action] at [target]: Nick's free use or the Bonus Action, the off-hand mark, then
 * the attack, without the ability modifier's damage unless the attacker fights with Two-Weapon Fighting.
 */
internal fun Actor.offHand(choice: TurnChoice.OffHand): Pair<List<DndEvent>, DndFrame> {
    val paid = if (choice.nick) DndEvent.OncePerTurnUsed(id, NICK_USED) else DndEvent.BudgetSpent(id, Actor.Budget.Part.BonusAction)
    val styled = build?.passives.orEmpty().contains(Passive.TwoWeaponFighting)
    val attack = DndFrame.AttackRoll(id, choice.action, choice.target, withoutModifier = !styled)
    return listOf(paid, DndEvent.OncePerTurnUsed(id, OFF_HAND_USED)) to attack
}

/** The action of this mark's attack with a Light weapon; null for any other mark. */
private val Actor.TurnMark.lightAttack: KnownAction.Id?
    get() = when (this) {
        is Actor.TurnMark.LightAttack -> action
        is Actor.TurnMark.Named -> null
    }
