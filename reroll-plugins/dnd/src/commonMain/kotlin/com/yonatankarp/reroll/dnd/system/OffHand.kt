package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.equipment.Weapon
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.sight.feetBetween
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult

// The extra attack with a Light weapon in the other hand, after an attack with a Light weapon.

private val OFF_HAND_USED = Actor.TurnMark.of("offhand")

private val NICK_USED = Actor.TurnMark.of("mastery:nick")

/** The weapon behind [action], if it is one a character wields or throws. */
private fun weaponOf(action: KnownAction.Id, rulebook: Rulebook): Weapon? = when (action) {
    is KnownAction.Id.Wielded -> rulebook.weapon(action.weapon)
    is KnownAction.Id.Thrown -> rulebook.weapon(action.weapon)
    is KnownAction.Id.Printed, KnownAction.Id.UnarmedStrike, is KnownAction.Id.Cast -> null
}

/** The item [action] wields in hand or throws; null for any other action. */
private fun itemOf(action: KnownAction.Id): ContentId? = when (action) {
    is KnownAction.Id.Wielded -> action.weapon
    is KnownAction.Id.Thrown -> action.weapon
    is KnownAction.Id.Printed, KnownAction.Id.UnarmedStrike, is KnownAction.Id.Cast -> null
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
 * attack, an attack with each Light weapon it knows, swung in melee at each foe in its reach it may attack ([foesOf]),
 * or thrown at each foe its throw reaches ([foesInReach]), in the order. The weapon is another than the one it attacked
 * with: another item, or a copy of it still at hand besides each it swung (one it threw has left its hand). It costs the
 * Bonus Action, or nothing once a turn with a weapon whose Nick it has mastered.
 */
internal fun Actor.offHandAttacks(state: DndState, rulebook: Rulebook): List<TurnChoice> {
    val used = usedThisTurn.mapNotNull { it.lightAttack }
    // A light burning in its hand leaves no hand for a second weapon.
    if (used.isEmpty() || OFF_HAND_USED in usedThisTurn || holdsALight) return emptyList()
    val foes = state.foesOf(this, rulebook)
    return knownActions(rulebook).flatMap { known ->
        val action = known.id
        val weapon = weaponOf(action, rulebook)
        val reach = known.attack.range
        val thrown = action is KnownAction.Id.Thrown
        if (weapon == null || !(reach.isMelee || thrown) || Weapon.Property.Light !in weapon.properties) return@flatMap emptyList()
        val item = itemOf(action)
        val swung = used.count { it is KnownAction.Id.Wielded && it.weapon == item }
        val another = used.any { itemOf(it) != item } || atHand().count { it == item } > swung
        val nick = masteryOf(action, rulebook) == Weapon.Mastery.Nick && NICK_USED !in usedThisTurn
        if (!another || (!nick && !budget.bonusAction)) return@flatMap emptyList()
        val targets = if (thrown) foesInReach(known, state, rulebook) else foes.filter { state.feetBetween(this, it) <= reach.feet }
        targets.map { TurnChoice.OffHand(action, it.id, it.looks(rulebook), nick) }
    }
}

/**
 * [this] creature's off-hand [choice]: Nick's once-a-turn use when it is made with Nick, the off-hand mark, then the
 * attack, without the ability modifier's damage unless the attacker fights with Two-Weapon Fighting. The Bonus Action
 * it takes without Nick is its choice's cost ([TurnChoice.cost]).
 */
internal fun Actor.offHand(choice: TurnChoice.OffHand): SystemResult<DndEvent, DndFrame, DndResume> {
    val nicked = listOfNotNull(DndEvent.OncePerTurnUsed(id, NICK_USED).takeIf { choice.nick })
    val styled = build?.passives.orEmpty().contains(Passive.TwoWeaponFighting)
    val attack = DndFrame.AttackRoll(id, choice.action, choice.target, withoutModifier = !styled)
    return SystemResult(
        events = (nicked + DndEvent.OncePerTurnUsed(id, OFF_HAND_USED)).map { Occurrence.Own(it) },
        next = listOf(Next.Run(attack)),
    )
}

/**
 * How much of [action]'s first damage an off-hand attack with it leaves out: the weapon's ability modifier above 0,
 * none for an attacker who fights with Two-Weapon Fighting.
 */
fun Actor.offHandLeftOut(action: KnownAction.Id, rulebook: Rulebook): Int =
    if (build?.passives.orEmpty().contains(Passive.TwoWeaponFighting)) 0 else maxOf(0, weaponModifier(action, rulebook))

/** The action of this mark's attack with a Light weapon; null for any other mark. */
private val Actor.TurnMark.lightAttack: KnownAction.Id?
    get() = when (this) {
        is Actor.TurnMark.LightAttack -> action
        is Actor.TurnMark.Named -> null
    }
