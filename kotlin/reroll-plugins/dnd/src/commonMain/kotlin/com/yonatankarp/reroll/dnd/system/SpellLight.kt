package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.ground.Glow
import com.yonatankarp.reroll.dnd.sight.Shed
import com.yonatankarp.reroll.dnd.sight.shed
import com.yonatankarp.reroll.dnd.sight.squareOf
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Automatic
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier

// The highest level of a spell whose light a spell's Darkness dispels where the two overlap.
private val DISPELLED_UP_TO = Spell.Level.of(2)

/**
 * [caster] sheds its [spell]'s [glows] from [source], cast at [level]: one held with Concentration begins it first,
 * ending any it had, and lasts at most the spell's minutes; any other lasts until the fight ends. A light it holds goes
 * where it goes; a darkness spreads from the square it stands on, and dispels each spell's light of level 2 or lower
 * whose light falls on a square of its own: that spell ends, with its caster's Concentration where it was held so.
 * shortcut: a darkness spreads from its caster's square, one of the points it may choose, as no point is aimed at; a
 * caster with no square sheds none, and a light outlasts no fight.
 */
internal fun DndState.glowed(caster: Actor, spell: Spell, source: ActiveEffect.Source, glows: Automatic.Glows, level: Spell.Level): List<DndEvent> {
    val at = if (glows.follows) null else squareOf(caster) ?: return emptyList()
    val lit = Modifier.Lit(glows.glow, at, level)
    val effect = if (glows.lingers) {
        ActiveEffect(source, caster.id, ActiveEffect.What.Changes(lit), ActiveEffect.Lasts.WhileConcentrating, runsOutAfter(caster, spell))
    } else {
        ActiveEffect(source, caster.id, ActiveEffect.What.Changes(lit), ActiveEffect.Lasts.UntilEnded)
    }
    val begun = if (glows.lingers) concentrationBegun(caster, source) else emptyList()
    val dispelled = when (glows.glow) {
        is Glow.Darkness -> at?.let { dispelledBy(Shed(caster, effect, lit, it)) }.orEmpty()
        is Glow.Shining -> emptyList()
    }
    return (begun + dispelled + DndEvent.EffectAdded(caster.id, effect)).distinct()
}

// Each spell's light of level 2 or lower that [darkness] overlaps, ended, with the Concentration it was held by; a
// light no magic makes, as a torch's, has no level and is only outshone where the darkness falls.
private fun DndState.dispelledBy(darkness: Shed): List<DndEvent> {
    val terrain = checkNotNull(combat) { "No fight is on" }.terrain
    val dark = darkness.squares(terrain)
    return shed.filter { it.lit.glow is Glow.Shining && it.lit.level.dispelled() && it.squares(terrain).any(dark::contains) }
        .map { light ->
            val caster = actors[light.effect.caster]
            if (caster != null && caster.concentratingOn == light.effect.source) {
                DndEvent.ConcentrationEnded(caster.id)
            } else {
                DndEvent.EffectEnded(light.bearer.id, light.effect.source, light.effect.caster)
            }
        }.distinct()
}

// Whether a light of this level is ended by a darkness: a spell's of level 2 or lower, never one no magic makes.
private fun Spell.Level?.dispelled(): Boolean = this != null && this <= DISPELLED_UP_TO
