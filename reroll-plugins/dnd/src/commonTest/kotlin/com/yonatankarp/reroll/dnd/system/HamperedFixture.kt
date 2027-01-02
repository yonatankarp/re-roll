package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Modifier

// What hampers a creature's turns, as a copper dragon's Slowing Breath leaves: no Reactions, an action or a Bonus Action
// but not both, and half its speed, each as an effect of its own.

/** What a breath that hampers leaves of [modifier]. */
fun hamperedBy(modifier: Modifier) = ActiveEffect(
    ActiveEffect.Source.of("test:slowing-breath"), THE_RUIN, ActiveEffect.What.Changes(modifier), ActiveEffect.Lasts.UntilEnded,
)

/** [this] creature under each of [modifiers] besides what it bears. */
fun Actor.hampered(vararg modifiers: Modifier): Actor = copy(effects = effects + modifiers.map(::hamperedBy))

/** [this] creature kept from taking any Reaction, its own still left to it. */
fun Actor.takingNoReactions(): Actor = hampered(Modifier.NoReactions)
