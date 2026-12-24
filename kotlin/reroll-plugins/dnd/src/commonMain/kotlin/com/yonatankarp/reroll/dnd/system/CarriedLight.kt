package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.equipment.Item
import com.yonatankarp.reroll.dnd.grid.ground.Glow
import com.yonatankarp.reroll.dnd.grid.ground.Light
import com.yonatankarp.reroll.dnd.sight.lightAt
import com.yonatankarp.reroll.dnd.sight.squareOf
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.dnd.state.lessOne
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.event.Occurrence

// A light a creature carries, as a torch or a lantern, burning in its hand: lit with a Tinderbox as a fight starts where
// it would see nothing without it, or with a Bonus Action, and put out with the Utilize action. No magic makes it, so a
// spell's Darkness outshines it where it falls and ends nothing. It burns on past the fight, for the hours the hours that
// pass spend: one that burns fuel, as a lamp burns Oil, is filled from a flask of it as it is lit and goes out once it has
// none left, and lighting it again fills it from another flask; one that burns itself, as a torch, burns its own hours
// and is used up as it burns out, so lighting another takes another.
// shortcut: hands are counted only so far that a light is lit by a creature with no shield at hand, and while it burns
// its weapons are swung in one hand, a Two-Handed one not at all, and no off-hand attack is made, until it is put out
// with the Utilize action (weaker: less light, and the light is never dropped for free to swing in both hands).
// shortcut: a light keeps no burn time while it is out, so one put out, or put out as a fight underwater starts, loses
// the fuel it had left, and one that burns itself, as a torch, is used up; outside a fight it is never put out, so it
// burns on through rests; a fight's minutes spend none, and each scene gone on to spends an hour (weaker: more burnt);
// upgrade when burn time is kept in minutes.

/** Where a light a creature holds burning reads in effects: one at a time. */
internal val CARRIED_LIGHT = ActiveEffect.Source.of("light")

/** Whether it holds a light burning. */
internal val Actor.holdsALight: Boolean get() = effects.any { it.source == CARRIED_LIGHT }

/** Whether it carries, at hand or stowed, something that lights a light, as a Tinderbox. */
private fun Actor.carriesKindling(rulebook: Rulebook): Boolean = inventory.items.any { rulebook.item(it)?.kindles == true }

/**
 * The flask of [fuel] it carries, at hand or stowed: an item of the same name as the fuel, whichever plugin it comes
 * from, so a book's copy of it burns alike (what it carries is all items); null with none.
 */
private fun Actor.flaskOf(fuel: Item.Fuel): ContentId? = inventory.items.firstOrNull { it.name == fuel.item.name }

/**
 * The light it lights first: the first item it carries that sheds light and that it can light, with something to light
 * it with, and a flask of the fuel it burns where it burns one; null with none.
 */
private fun Actor.lightCarried(rulebook: Rulebook): TurnChoice.LightUp? = inventory.items.takeIf { carriesKindling(rulebook) }
    ?.filter { item -> rulebook.item(item)?.fuel?.let { flaskOf(it) != null } ?: true }
    ?.firstNotNullOfOrNull { TurnChoice.LightUp.of(it, rulebook) }

/**
 * Whether its hands are too full to cast [spell]: one takes a hand ([Spell.takesAHand]) while a light burns in one of
 * its hands and a weapon is at hand for the other.
 */
// shortcut: no weapon is taken for a spellcasting focus, and no feat lets it cast with its hands full (weaker: fewer
// spells); upgrade when a focus or War Caster plays.
internal fun Actor.handsTooFullFor(spell: Spell, rulebook: Rulebook): Boolean =
    spell.takesAHand && holdsALight && atHand().any { rulebook.weapon(it) != null }

/** Whether it has a hand to spare for a light: no shield at hand. */
private fun Actor.hasAHandToSpare(rulebook: Rulebook): Boolean = atHand().none { rulebook.shield(it) != null }

/**
 * [bearer] lights [light], which sheds [glow] round it until it puts it out or its burn time runs out: one that burns
 * fuel is filled from a flask of it first, for the flask's hours, and with no flask it lights nothing; one that burns
 * itself burns its own hours.
 */
private fun lit(bearer: Actor, light: ContentId, glow: Glow.Shining, rulebook: Rulebook): List<DndEvent> {
    val item = rulebook.item(light)
    val fuel = item?.fuel
    val flask = fuel?.let { bearer.flaskOf(it) }
    if (fuel != null && flask == null) return emptyList()
    val burning = Modifier.Lit(glow, null, null, fuelLeft = item?.burnHours)
    return listOfNotNull(flask?.let { DndEvent.ItemUsed(bearer.id, it) }) + DndEvent.EffectAdded(
        bearer.id,
        ActiveEffect(CARRIED_LIGHT, bearer.id, ActiveEffect.What.Changes(burning), ActiveEffect.Lasts.UntilEnded),
    )
}

/**
 * The lights the [party] light as this fight starts: each hero above 0 Hit Points with no Darkvision and no light
 * burning already who stands where the light is less than bright and carries a light it can light, with a hand to
 * spare for it.
 */
internal fun DndState.lightsLitBy(party: List<Actor>, rulebook: Rulebook): List<DndEvent> = party.flatMap { hero ->
    val light = hero.lightCarried(rulebook)
    val lights = hero.hp > 0 && !hero.holdsALight && hero.senses(rulebook).darkvision == 0 &&
        lightAt(squareOf(hero)) != Light.Bright && hero.hasAHandToSpare(rulebook)
    light?.takeIf { lights }?.let { lit(hero, it.item, it.glow, rulebook) }.orEmpty()
}

/** The lights the [party] hold burning that go out as a fight underwater starts, where no flame burns. */
internal fun quenched(party: List<Actor>, rulebook: Rulebook): List<DndEvent> =
    party.filter { it.holdsALight }.flatMap { goneOut(it, rulebook) }

/** The light [bearer] holds going out, and the item burning itself in it used up with it, as a torch. */
private fun goneOut(bearer: Actor, rulebook: Rulebook): List<DndEvent> =
    listOf(DndEvent.EffectEnded(bearer.id, CARRIED_LIGHT, bearer.id)) + listOfNotNull(bearer.burningItself(rulebook)?.let { DndEvent.ItemUsed(bearer.id, it) })

/** The item it carries that burns itself in the light it holds, as a torch; null when it holds none, or a lamp. */
fun Actor.burningItself(rulebook: Rulebook): ContentId? {
    val glow = (effects.firstOrNull { it.source == CARRIED_LIGHT }?.modifier as? Modifier.Lit)?.glow ?: return null
    return inventory.items.firstOrNull { rulebook.item(it)?.let { item -> item.sheds == glow && item.burnsFor != null } == true }
}

/**
 * The items burning themselves, as torches, that [hours] passing burns out, each used up as its light goes out: the
 * light's end is the time passing's own ([DndState]'s clock), so they land in the same step.
 */
internal fun DndState.burnedOut(hours: Int, rulebook: Rulebook): List<DndEvent> = actors.values.mapNotNull { actor ->
    val left = actor.effects.firstOrNull { it.source == CARRIED_LIGHT }?.burning?.fuelLeft ?: return@mapNotNull null
    actor.burningItself(rulebook)?.takeIf { left <= hours }?.let { DndEvent.ItemUsed(actor.id, it) }
}

/**
 * The Bonus Action's choice of lighting the first light it carries and can light where it stands in less than Bright
 * Light, with no light burning already and a hand to spare for it, and never underwater, where no flame burns; null
 * where it can't.
 */
internal fun Actor.lightingOffered(state: DndState, rulebook: Rulebook): TurnChoice.LightUp? = when {
    holdsALight || state.combat?.underwater == true || state.lightAt(state.squareOf(this)) == Light.Bright ||
        !hasAHandToSpare(rulebook) -> null
    else -> lightCarried(rulebook)
}

/**
 * The light it holds burning going out as [item] leaves it, when nothing else it still carries sheds that light; null
 * when it holds none, or keeps another.
 */
internal fun Actor.lightGoneWith(item: ContentId, rulebook: Rulebook): DndEvent? {
    val glow = (effects.firstOrNull { it.source == CARRIED_LIGHT }?.modifier as? Modifier.Lit)?.glow ?: return null
    return DndEvent.EffectEnded(id, CARRIED_LIGHT, id).takeIf { inventory.items.lessOne(item).none { rulebook.item(it)?.sheds == glow } }
}

/** The Utilize action's choice of putting out the light it holds burning; null with none. */
internal val Actor.dousingOffered: TurnChoice.Douse? get() = TurnChoice.Douse.takeIf { holdsALight }

/** [bearer] lights its [light], shedding [glow]. */
internal fun lightingUp(bearer: Actor, light: ContentId, glow: Glow.Shining, rulebook: Rulebook): List<Occurrence<DndEvent>> =
    lit(bearer, light, glow, rulebook).map { Occurrence.Own(it) }

/** [bearer] puts out the light it holds: one burning itself, as a torch, is used up with it. */
internal fun dousing(bearer: Actor, rulebook: Rulebook): List<Occurrence<DndEvent>> = goneOut(bearer, rulebook).map { Occurrence.Own(it) }
