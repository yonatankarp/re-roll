package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.Attack
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.AttackOutcome
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.Modifier

// A stat block's Reaction that raises its Armor Class against an attack roll that hits it, as a Parry: taken at once,
// never asked, and only where it turns the hit into a miss. One that lasts, as a mage's Shield, keeps the bonus on until
// the start of the monster's next turn.

/**
 * The Parry [this] creature takes against an attack roll of [total] with [attack] that hits it at [armorClass] (its
 * cover counted), by its printed place: the first its stat block prints whose bonus turns the hit into a miss, and that holds against the
 * attack (a melee one, where the Parry is only against those) and has a use left. None for a creature with no stat block, as a hero, on a Critical
 * Hit, which hits whatever the Armor Class, nor while it has no Reaction or is Incapacitated (an attack is never rolled
 * at a creature already down).
 */
internal fun Actor.parryAgainst(attack: Attack, total: Int, armorClass: Int, critical: Boolean, rulebook: Rulebook): Map.Entry<Int, Monster.Parry>? {
    // shortcut: a Parry's "while holding a weapon" is taken as always met, since nothing in play takes a monster's weapon
    // from it (`disarm` is told, and the data writes no `holding`). Upgrade: check the weapon held once `disarm` plays.
    if (critical || !budget.reaction || isIncapacitated) return null
    val statBlock = monster?.let(rulebook::monster) ?: return null
    return statBlock.parries.entries.firstOrNull { (place, it) ->
        (!it.melee || attack.range.isMelee) && total < armorClass + it.bonus && hasUseOf(KnownAction.Id.Printed(place), rulebook)
    }
}

/**
 * [report]'s attack roll with [attack] as [target] answers it: where the roll hits and the target takes a Parry
 * ([parryAgainst]), its Reaction spent on the Parry's place and a use of it where its uses are limited, the bonus kept on
 * the target until its next turn starts where the Parry lasts, and the roll reported as a miss at the Armor Class the
 * Parry raised; null where it takes none.
 */
internal fun parried(report: DndEvent.RollReported, attack: Attack, target: Actor, rulebook: Rulebook): Parried? {
    val against = report.against as? DndEvent.RollReported.Against.Attack ?: return null
    val hit = against.outcome as? AttackOutcome.Hit ?: return null
    val (place, parry) = target.parryAgainst(attack, report.total, against.armorClass, hit.critical, rulebook) ?: return null
    val missed = report.copy(against = against.copy(armorClass = against.armorClass + parry.bonus, outcome = AttackOutcome.Miss))
    val kept = ActiveEffect(
        ActiveEffect.Source.ofPrinted(place), target.id, ActiveEffect.What.Changes(Modifier.ArmorClassBonus(parry.bonus)),
        ActiveEffect.Lasts.UntilCastersNextTurn,
    )
    val lasting = listOfNotNull(DndEvent.EffectAdded(target.id, kept).takeIf { parry.lasts })
    val spent = listOf(DndEvent.BudgetSpent(target.id, Actor.Budget.Part.Reaction, place = place)) +
        target.useSpentOn(KnownAction.Id.Printed(place), rulebook) + lasting
    return Parried(spent, missed, parry.strikesWith?.let(KnownAction.Id::Printed))
}

/**
 * A hit parried: what the target [spent] on it (its Reaction, a use, and the bonus kept where the Parry lasts), the
 * attack roll [report]ed as the miss it now is, and the attack it [strikesBack] with at the attacker, if any.
 */
internal class Parried(val spent: List<DndEvent>, val report: DndEvent.RollReported, val strikesBack: KnownAction.Id.Printed?)
