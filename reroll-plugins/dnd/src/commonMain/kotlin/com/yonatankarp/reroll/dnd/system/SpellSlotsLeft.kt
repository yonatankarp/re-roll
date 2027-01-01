package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.creature.form.Kept
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.system.Refusal

// Which spell slots a caster has left to cast a levelled spell with.

/**
 * Whether [this] creature has what [action] spends besides its action: a slot for a levelled spell, and for a spell,
 * whether it can cast one at all ([canCast]) with an action that may be the Magic action ([onSurgedAction]); a use left
 * of a stat block's action of limited use ([hasUseOf]). A stat block's spell attack casts a spell, so nothing barred
 * from spells makes it ([barredFrom]).
 */
internal fun Actor.canAfford(action: KnownAction, rulebook: Rulebook): Boolean = when (action.cost) {
    KnownAction.Cost.Action -> spellOf(action.id)?.let(::canCastWithAction) ?: true
    KnownAction.Cost.ActionAndSpellSlot -> spellOf(action.id)?.let(::canCastWithAction) ?: false
    KnownAction.Cost.ActionAndUse -> hasUseOf(action.id, rulebook)
} && !barredFrom(action.id, rulebook)

// shortcut: every `type: spell` attack counts as a cast, so an older stat block's spell attack that no Spellcasting casts
// (one its Multiattack makes, which common practice reads as no spell) is barred and makes no Opportunity Attack too,
// weaker than printed; upgrade when the data marks which spell attacks a Spellcasting casts.

/**
 * Whether [action] is [this] creature's stat block's spell attack, or a save or sure action its Spellcasting casts, any of
 * which casts a spell, as its Spellcasting does.
 */
internal fun Actor.castsAPrintedSpell(action: KnownAction.Id, rulebook: Rulebook): Boolean =
    action is KnownAction.Id.Printed && build == null &&
        statBlock(rulebook).let {
            it.action(action.index)?.spell == true || it.saveAction(action.index)?.spell == true || it.sureAction(action.index)?.spell != null
        }

/** Whether [action] is a stat block's spell attack ([castsAPrintedSpell]) while an effect bars [this] creature from spells. */
internal fun Actor.barredFrom(action: KnownAction.Id, rulebook: Rulebook): Boolean =
    barredFromSpells && castsAPrintedSpell(action, rulebook)

/**
 * Whether [this] creature has what casting [spell] spends besides its action: for a levelled spell a slot, and the second
 * slot it spends besides where it spends one ([secondSlotFor]), and no slot spent yet this turn, as only one spell is
 * cast with slots a turn. Nothing is cast while an effect bars it from spells, as Rage does.
 */
internal fun Actor.canCast(spell: Spell): Boolean = !barredFromSpells &&
    (spell.isCantrip || (slotToSpend(spell)?.let { hasSecondSlotFor(spell, it) } == true && SLOT_SPENT !in usedThisTurn))

// Whether [this] creature can cast [spell] with its action: [canCast], with an action that may be the Magic action.
private fun Actor.canCastWithAction(spell: Spell): Boolean = canCast(spell) && !onSurgedAction

/**
 * Whether [this] creature can cast [spell] now, on its turn: with the part of its turn the spell's casting time spends,
 * an action that may be the Magic action, as Action Surge's may not ([onSurgedAction]), and [canCast]. A spell cast with
 * the Reaction waits for what it answers.
 */
internal fun Actor.canCastNow(spell: Spell): Boolean = when (spell.castingTime) {
    Spell.CastingTime.Action -> budget.action && !onSurgedAction
    Spell.CastingTime.BonusAction -> budget.bonusAction
    Spell.CastingTime.Reaction -> false
} && canCast(spell)

/** The part of a turn casting [spell] spends. */
internal val Spell.CastingTime.part: Actor.Budget.Part
    get() = when (this) {
        Spell.CastingTime.Action -> Actor.Budget.Part.Action
        Spell.CastingTime.BonusAction -> Actor.Budget.Part.BonusAction
        Spell.CastingTime.Reaction -> Actor.Budget.Part.Reaction
    }

/** What [this] creature spends on a slot of [level]: the slot, and in a fight the turn's one slot. */
internal fun Actor.slotSpent(level: Spell.Level, state: DndState): List<DndEvent> =
    listOf(DndEvent.ResourceSpent(id, spellSlot(level), 1)) +
        listOfNotNull(DndEvent.OncePerTurnUsed(id, SLOT_SPENT).takeIf { state.combat != null })

/**
 * What [this] creature spends on casting [spell] with a slot of [level]: that slot ([slotSpent]), then the second slot it
 * spends besides where it spends one ([secondSlotFor]).
 */
internal fun Actor.slotsSpentOn(spell: Spell, level: Spell.Level, state: DndState): List<DndEvent> =
    slotSpent(level, state) + listOfNotNull(
        spell.alsoSpends?.let {
            val second = checkNotNull(secondSlotOn(spell, level)) { "${id.value} has no second slot left for ${spell.id}" }
            DndEvent.ResourceSpent(id, spellSlot(second), 1)
        },
    )

/** The second slot casting [spell] with a slot of [first] spends besides it ([secondSlotFor]); null where it spends none or none is left. */
internal fun Actor.secondSlotOn(spell: Spell, first: Spell.Level): Spell.Level? = spell.alsoSpends?.let { secondSlotFor(it, first) }

/**
 * The second slot a spell spends besides its own of [first], of [least] level or higher, as Contingency spends the
 * slot of the spell it stores: the lowest left once the first is spent.
 */
private fun Actor.secondSlotFor(least: Spell.Level, first: Spell.Level): Spell.Level? =
    build?.spellSlots?.levelsLeft { spent[spellSlot(it)] + if (it == first) 1 else 0 }.orEmpty().firstOrNull { it >= least }

// Whether [this] creature has the second slot [spell] spends besides its own of [first], or it spends none.
private fun Actor.hasSecondSlotFor(spell: Spell, first: Spell.Level): Boolean =
    spell.alsoSpends?.let { secondSlotFor(it, first) != null } ?: true

/** Whether [this] creature has spent a spell slot this turn, the one it may spend a turn. */
internal val Actor.spentASlotThisTurn: Boolean get() = SLOT_SPENT in usedThisTurn

/** The spell [action] casts, when it casts one [this] creature's character knows. */
internal fun Actor.spellOf(action: KnownAction.Id): Spell? = when (action) {
    is KnownAction.Id.Cast -> build?.spellsWith(prepared)?.find { it.id == action.spell }
    is KnownAction.Id.Printed, is KnownAction.Id.Wielded, is KnownAction.Id.Thrown, KnownAction.Id.UnarmedStrike -> null
}

/** The spell [spell] that [this] creature's character knows; refused as a damaged save's when it knows no such spell. */
internal fun Actor.knownSpell(spell: Spell.Id): Spell =
    spellOf(KnownAction.Id.Cast(spell)) ?: throw Refusal("${id.value} knows no spell $spell")

/** The slot casting [spell] spends unless a higher one is chosen: the lowest left of its level or higher. */
fun Actor.slotToSpend(spell: Spell): Spell.Level? = slotsLeft().firstOrNull { it >= spell.level }

/**
 * The higher slots worth offering for [spell]: those left above the one it would spend, if a higher slot adds to it,
 * each leaving the second slot it spends besides where it spends one ([secondSlotFor]).
 */
internal fun Actor.upcastSlots(spell: Spell): List<Spell.Level> {
    val lowest = slotToSpend(spell)
    if (!spell.upcasts || lowest == null) return emptyList()
    return slotsLeft().filter { it > lowest && hasSecondSlotFor(spell, it) }
}

/**
 * The slot casting [action] spends, after the action: none for anything but a levelled spell, else the [chosen] one,
 * or with none chosen the lowest left that will do.
 */
internal fun Actor.slotFor(action: KnownAction.Id, chosen: Spell.Level?): Spell.Level? {
    val spell = spellOf(action)?.takeUnless { it.level.isCantrip } ?: return null
    return chosen ?: checkNotNull(slotToSpend(spell)) { "${id.value} has no slot left for ${spell.id}" }
}

/** The slot of [level] as the resource a cast spends. */
internal fun spellSlot(level: Spell.Level): Actor.Resource = Actor.Resource.SpellSlot(level.value)

/** How many spell slots [this] creature has left, of every level. */
internal fun Actor.slotsLeftCount(): Int = build?.spellSlots?.countLeft { spent[spellSlot(it)] } ?: 0

private val SLOT_SPENT = Actor.TurnMark.of("slotSpent")

private fun Actor.slotsLeft(): List<Spell.Level> =
    build?.spellSlots?.levelsLeft { spent[spellSlot(it)] }.orEmpty()

/** Barred from casting: by an effect that bars spells, or in a form that does not keep its spells. */
internal val Actor.barredFromSpells: Boolean get() =
    effects.any { it.modifier == Modifier.NoSpells } || form?.let { Kept.Spells !in it.keeps } == true
