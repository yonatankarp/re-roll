package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId

// The marks on a creature, as Hunter's Mark leaves: dice its marker's hits on it deal more.

/** The marks [marker] has left on [this] creature, one a source, in the order they were left. */
internal fun Actor.marksBy(marker: ActorId): List<Modifier.Marked> =
    effects.filter { it.caster == marker }.mapNotNull { effect -> (effect.modifier as? Modifier.Marked)?.let { effect.source to it } }
        .distinctBy { (source, _) -> source }.map { (_, mark) -> mark }

/** What these dice come to on average, as a mark adds them to a hit before the bearer's defences. */
internal val DiceExpression.average: Double get() = count * (die.sides + 1) / 2.0
