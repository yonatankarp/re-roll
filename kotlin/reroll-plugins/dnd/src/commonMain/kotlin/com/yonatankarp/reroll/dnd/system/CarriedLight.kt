package com.yonatankarp.reroll.dnd.system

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
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.plugin.PluginId

// A light a creature carries, as a torch or a lantern, burning in its hand: lit as a fight starts where it would see
// nothing without it, or with the Utilize action, and put out the same way. No magic makes it, so a spell's Darkness
// outshines it where it falls and ends nothing.
// shortcut: hands are counted only so far that a light is lit by a creature with no shield at hand, and while it burns
// its weapons are swung in one hand, a Two-Handed one not at all, and no off-hand attack is made, until it is put out
// with the Utilize action (weaker: less light, and the light is never dropped for free to swing in both hands); its
// burn time never runs out within a fight, so it is not kept.
// shortcut: a light is lit only by a hero carrying a Tinderbox, and a lamp or lantern only with Oil, the oil-burners
// listed by id (book copies don't light); upgrade with a fuel/kindling field in the data.

/** Where a light a creature holds burning reads in effects: one at a time. */
internal val CARRIED_LIGHT = ActiveEffect.Source.of("light")

/** Whether it holds a light burning. */
internal val Actor.holdsALight: Boolean get() = effects.any { it.source == CARRIED_LIGHT }

/** The SRD's item named [name]. */
private fun srdItem(name: String) = ContentId(PluginId.of("srd52"), "item", name)

/** The Tinderbox a light is lit with. */
private val TINDERBOX = srdItem("tinderbox")

/** The Oil a lamp or lantern burns. */
private val OIL = srdItem("oil")

/** The lights that burn [OIL]. */
private val OIL_BURNERS = setOf(srdItem("lamp"), srdItem("lantern-bullseye"), srdItem("lantern-hooded"))

/** Whether it carries [item], at hand or stowed. */
private fun Actor.carries(item: ContentId): Boolean = item in inventory.items

/**
 * The light it lights first: the first item it carries that sheds light and that it can light, with a Tinderbox, and
 * Oil for one that burns it; null with none.
 */
private fun Actor.lightCarried(rulebook: Rulebook): TurnChoice.LightUp? = inventory.items.takeIf { carries(TINDERBOX) }
    ?.filter { it !in OIL_BURNERS || carries(OIL) }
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

/** [bearer] holds a light burning that sheds [glow] round it until it puts it out or the fight ends. */
private fun lit(bearer: Actor, glow: Glow.Shining) = DndEvent.EffectAdded(
    bearer.id,
    ActiveEffect(CARRIED_LIGHT, bearer.id, ActiveEffect.What.Changes(Modifier.Lit(glow, null, null)), ActiveEffect.Lasts.UntilEnded),
)

/**
 * The lights the [party] light as this fight starts: each hero above 0 Hit Points with no Darkvision who stands where
 * the light is less than bright and carries a light it can light, with a hand to spare for it.
 */
internal fun DndState.lightsLitBy(party: List<Actor>, rulebook: Rulebook): List<DndEvent> = party.mapNotNull { hero ->
    val light = hero.lightCarried(rulebook)
    val lights = hero.hp > 0 && hero.senses(rulebook).darkvision == 0 &&
        lightAt(squareOf(hero)) != Light.Bright && hero.hasAHandToSpare(rulebook)
    light?.takeIf { lights }?.let { lit(hero, it.glow) }
}

/**
 * The Utilize action's choices for a light: putting out the one it holds burning, or else lighting the first it carries
 * and can light where it stands in less than Bright Light, with a hand to spare for it, and never underwater, where no flame burns.
 */
internal fun Actor.lighting(state: DndState, rulebook: Rulebook): List<TurnChoice> = when {
    holdsALight -> listOf(TurnChoice.Douse)
    state.combat?.underwater == true || state.lightAt(state.squareOf(this)) == Light.Bright || !hasAHandToSpare(rulebook) -> emptyList()
    else -> listOfNotNull(lightCarried(rulebook))
}

/** [bearer] lights its light, shedding [glow]. */
internal fun lightingUp(bearer: Actor, glow: Glow.Shining): List<Occurrence<DndEvent>> = listOf(Occurrence.Own(lit(bearer, glow)))

/** [bearer] puts out the light it holds. */
internal fun dousing(bearer: Actor): List<Occurrence<DndEvent>> =
    listOf(Occurrence.Own(DndEvent.EffectEnded(bearer.id, CARRIED_LIGHT, bearer.id)))
