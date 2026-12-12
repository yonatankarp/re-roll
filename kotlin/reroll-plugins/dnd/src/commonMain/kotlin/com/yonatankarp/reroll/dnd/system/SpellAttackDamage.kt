package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.damage.Damage
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor

/** The damage a hit of [this] creature's spell attack [action] deals cast with a slot of [slot], its level or higher. */
internal fun Actor.spellAttackDamage(action: KnownAction.Id, slot: Spell.Level): Damage {
    val spell = checkNotNull(spellOf(action)) { "$action casts no spell" }
    val attack = checkNotNull(spell.resolves as? Spell.Resolution.Attack) { "$action makes no spell attack" }
    return attack.damageWith(spell.levelsAbove(slot))
}
