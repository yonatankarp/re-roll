package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.spellcasting.SHIELD
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence

// The wizard's wards and Acid Arrow's acid: Mage Armor (a touch, a base Armor Class of 13 plus Dexterity while no
// armour is worn, until the fight ends), Shield (with the Reaction when an attack roll hits, 5 more Armor Class until
// the caster's next turn starts), and what Acid Arrow's hit leaves (2d4 Acid at the end of the target's next turn, 1d4
// more for each slot level above 2). The wizard pregen has Armor Class 12 (Dexterity 14); a goblin warrior's scimitar
// hits at +4.

const val SHIELD_KEY = "spell:srd52:spell/shield"

/** Mage Armor as the source of what it leaves. */
val MAGE_ARMOURED: ActiveEffect.Source = ActiveEffect.Source.of(MAGE_ARMOR_KEY)

/** Shield as the source of what it leaves. */
val SHIELDED: ActiveEffect.Source = ActiveEffect.Source.of(SHIELD_KEY)

/** Acid Arrow as the source of what it leaves. */
val ACID_BURNING: ActiveEffect.Source = ActiveEffect.Source.of(ACID_ARROW_KEY)

/** What [caster]'s Mage Armor leaves: a base Armor Class of 13 plus Dexterity, for its 8 hours, through fights. */
fun mageArmorFrom(caster: ActorId = ActorId.PLAYER) = ActiveEffect(
    MAGE_ARMOURED, caster, ActiveEffect.What.Changes(Modifier.ArmorClassBase(13)), ActiveEffect.Lasts.UntilEnded,
    lingers = ActiveEffect.Lingers.Lasting(8),
)

/** What [caster]'s Shield leaves on it: 5 more Armor Class until its next turn starts. */
fun shieldFrom(caster: ActorId = ActorId.PLAYER) = ActiveEffect(
    SHIELDED, caster, ActiveEffect.What.Changes(Modifier.ArmorClassBonus(5)), ActiveEffect.Lasts.UntilCastersNextTurn,
)

/** [caster] casting Shield with its Reaction and a slot of [slot]: 5 more Armor Class until its next turn starts. */
fun shieldTaken(caster: ActorId = ActorId.PLAYER, slot: Int = 1): List<Occurrence<DndEvent>> = listOf(
    DndEvent.BudgetSpent(caster, Actor.Budget.Part.Reaction, SHIELD.id),
    DndEvent.ResourceSpent(caster, Actor.Resource.SpellSlot(slot), 1),
    DndEvent.EffectAdded(caster, shieldFrom(caster)),
).map { Occurrence.Own(it) }

/** What [caster]'s Acid Arrow leaves on a creature it hits: [dice] of Acid at the end of its next turn. */
fun acidFrom(caster: ActorId = ActorId.PLAYER, dice: String = "2d4") = ActiveEffect(
    ACID_BURNING, caster,
    ActiveEffect.What.Changes(Modifier.DamageAtTurnEnd(DiceExpression.of(dice), DamageType.Acid)),
    ActiveEffect.Lasts.UntilCastersNextTurnEnds,
)
