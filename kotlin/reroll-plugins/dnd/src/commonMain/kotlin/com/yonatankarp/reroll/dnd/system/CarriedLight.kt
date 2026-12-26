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
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SceneAction

// A light a creature carries, as a torch or a lantern, burning in its hand: lit with a Tinderbox as a fight starts where
// it would see nothing without it, or with a Bonus Action, and put out with the Utilize action. No magic makes it, so a
// spell's Darkness outshines it where it falls and ends nothing. It burns on past the fight, for the hours the hours that
// pass spend: one that burns fuel, as a lamp burns Oil, is filled from a flask of it as it is lit and goes out once it has
// none left, and lighting it again fills it from another flask; put out before then, it keeps what it had left, and
// lighting it again burns that first, pouring no flask. One that burns itself, as a torch, burns its own hours and is
// used up as it burns out, so lighting another takes another. Outside a fight the player may put out its light from
// its sheet, between a scene's choices.
// shortcut: hands are counted only so far that a light is lit by a creature with no shield at hand, and while it burns
// its weapons are swung in one hand, a Two-Handed one not at all, and no off-hand attack is made, until it is put out
// with the Utilize action (weaker: less light, and the light is never dropped for free to swing in both hands).
// shortcut: a light that burns itself, as a torch or a candle, keeps no burn time while it is out, so one put out, or
// put out as a fight underwater starts, is used up whatever it had left (the Torch prints no relighting); fuel is kept
// apart by the item's id, so of two lamps alike only one keeps its oil and the other is filled again from a flask; a
// fight's minutes spend none, and each scene gone on to spends an hour (weaker: more burnt), and a lamp put out after
// it burned in a fight since the last scene gone on to keeps an hour less than it had left, for that fight's minutes
// (weaker: up to about an hour of Oil lost a fight, as a fight is ten rounds or so), so a lamp lit only for fights runs
// down; upgrade when burn time is kept in minutes and items one by one.
// shortcut: between a scene's choices only the player puts out its light, so a companion's burns on through rests
// (weaker: more fuel burnt); upgrade once a companion's sheet offers it.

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
 * it with, and, where it burns fuel, fuel kept in it from when it was put out or a flask of it; null with none.
 */
private fun Actor.lightCarried(rulebook: Rulebook): TurnChoice.LightUp? = inventory.items.takeIf { carriesKindling(rulebook) }
    ?.filter { item -> rulebook.item(item)?.fuel?.let { item in fuelKept || flaskOf(it) != null } ?: true }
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
 * fuel burns what it kept from when it was put out, or else is filled from a flask of it first, for the flask's hours,
 * and with neither it lights nothing; one that burns itself burns its own hours.
 */
private fun lit(bearer: Actor, light: ContentId, glow: Glow.Shining, rulebook: Rulebook): List<DndEvent> {
    val item = rulebook.item(light)
    val fuel = item?.fuel
    val kept = bearer.fuelKept[light].takeIf { fuel != null }
    val flask = fuel?.takeIf { kept == null }?.let { bearer.flaskOf(it) }
    if (fuel != null && kept == null && flask == null) return emptyList()
    val burning = Modifier.Lit(glow, null, null, fuelLeft = kept ?: item?.burnHours)
    val poured = flask?.let { DndEvent.ItemUsed(bearer.id, it) } ?: kept?.let { DndEvent.FuelKept(bearer.id, light, null) }
    return listOfNotNull(poured) + DndEvent.EffectAdded(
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

/**
 * Whether a light burning now burned in a fight since the last scene gone on to: one is going on, or one ended since.
 * A light is lit only in a fight, so one burning since the last scene gone on to burned through any fight since.
 */
private val DndState.lightsBurnedInAFight: Boolean get() = combat != null || foughtSinceSceneStep

/** The lights the [party] hold burning that go out as a fight underwater starts in this run, where no flame burns. */
internal fun DndState.quenched(party: List<Actor>, rulebook: Rulebook): List<DndEvent> =
    party.filter { it.holdsALight }.flatMap { goneOut(it, rulebook, lightsBurnedInAFight) }

/**
 * The light [bearer] holds going out: the item burning itself in it used up with it, as a torch, and the fuel left in
 * one that burns fuel, as a lamp, kept in it, an hour less when it [burnedInAFight], and none kept once that is none.
 */
private fun goneOut(bearer: Actor, rulebook: Rulebook, burnedInAFight: Boolean): List<DndEvent> {
    val lamp = bearer.lightHeld(rulebook) { it.fuel != null }
    val burnt = if (burnedInAFight) 1 else 0
    val left = bearer.effects.firstOrNull { it.source == CARRIED_LIGHT }?.burning?.fuelLeft?.minus(burnt)?.takeIf { it >= 1 }
    return listOf(DndEvent.EffectEnded(bearer.id, CARRIED_LIGHT, bearer.id)) + listOfNotNull(
        bearer.burningItself(rulebook)?.let { DndEvent.ItemUsed(bearer.id, it) },
        lamp?.let { item -> left?.let { DndEvent.FuelKept(bearer.id, item, it) } },
    )
}

/** The item it carries that sheds the light it holds burning, the first that is [such]; null when it holds none. */
fun Actor.lightHeld(rulebook: Rulebook, such: (Item) -> Boolean = { true }): ContentId? {
    val glow = (effects.firstOrNull { it.source == CARRIED_LIGHT }?.modifier as? Modifier.Lit)?.glow ?: return null
    return inventory.items.firstOrNull { rulebook.item(it)?.let { item -> item.sheds == glow && such(item) } == true }
}

/** The item it carries that burns itself in the light it holds, as a torch; null when it holds none, or a lamp. */
fun Actor.burningItself(rulebook: Rulebook): ContentId? = lightHeld(rulebook) { it.burnsFor != null }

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

/**
 * [bearer] puts out the light it holds: one burning itself, as a torch, is used up with it, and a lamp keeps its fuel,
 * an hour less after a fight.
 */
internal fun DndState.dousing(bearer: Actor, rulebook: Rulebook): List<Occurrence<DndEvent>> =
    goneOut(bearer, rulebook, lightsBurnedInAFight).map { Occurrence.Own(it) }

/** The answer, between a scene's choices, that has [bearer] put out the light it holds. */
fun dousingBetween(bearer: ActorId): Option.Id = Option.Id("douse:${bearer.value}")

/**
 * What the player can put out between a scene's choices, outside a fight, as from its sheet: the light it holds
 * burning, by the item that sheds it. None in a fight, where it takes the Utilize action.
 */
internal fun sceneDouseActions(state: DndState, rulebook: Rulebook): List<SceneAction<DndEffect>> {
    val player = state.actors[ActorId.PLAYER]?.takeIf { state.combat == null } ?: return emptyList()
    val item = player.lightHeld(rulebook) ?: return emptyList()
    return listOf(SceneAction(Option(dousingBetween(player.id), "Put out your ${rulebook.itemNamed(item).name}"), DndEffect.Douse(player.id)))
}

/** [douse]'s bearer puts out the light it holds, between a scene's choices; nothing once it holds none. */
internal fun DndState.dousedBetween(douse: DndEffect.Douse, rulebook: Rulebook): List<Occurrence<DndEvent>> =
    actors[douse.bearer]?.takeIf { it.holdsALight }?.let { dousing(it, rulebook) }.orEmpty()
