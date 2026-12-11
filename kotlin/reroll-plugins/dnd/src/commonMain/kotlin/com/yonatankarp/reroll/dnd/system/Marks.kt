package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId

// The marks on a creature, as Hunter's Mark leaves: dice its marker's hits on it deal more.

/** The marks [marker] has left on [this] creature, one a source, in the order they were left. */
internal fun Actor.marksBy(marker: ActorId): List<Modifier.Marked> =
    effects.filter { it.caster == marker }.mapNotNull { effect -> effect.modifier?.mark?.let { effect.source to it } }
        .distinctBy { (source, _) -> source }.map { (_, mark) -> mark }

/** This modifier when it marks its bearer; null for any other modifier. */
private val Modifier.mark: Modifier.Marked?
    get() = when (this) {
        is Modifier.Marked -> this
        is Modifier.Adds, is Modifier.ArmorClassBase, is Modifier.ArmorClassBonus, is Modifier.MaxHpBonus,
        is Modifier.DamageAtTurnEnd, is Modifier.Resists, is Modifier.DamageBonus, is Modifier.AdvantageOnChecksWith,
        is Modifier.AdvantageOnSavesWith, is Modifier.AdvantageOnSpellAttacksOf, is Modifier.SpellSaveDcBonusFor,
        Modifier.NoSpells, Modifier.NoHealing, Modifier.OpenToTheNextAttack, Modifier.AdvantageOnChecks,
        Modifier.AdvantageOnItsNextAttack, Modifier.DisadvantageOnItsNextAttack, Modifier.Slowed, Modifier.CannotMove,
        Modifier.NoOpportunityAttacks, Modifier.Halted,
        -> null
    }

/** What these dice come to on average, as a mark adds them to a hit before the bearer's defences. */
internal val DiceExpression.average: Double get() = count * (die.sides + 1) / 2.0
