package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.Glow
import com.yonatankarp.reroll.dnd.spellcasting.FAERIE_FIRE
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence

// Faerie Fire in the wizard pregen's hands, as its only levelled spell: each creature in a cube of 20 feet round a point
// within 60 feet, the wizard too, makes a Dexterity save against DC 13 (a goblin warrior adds 2) or is outlined until the
// wizard's Concentration ends, shedding Dim Light for 10 feet.

/** Where Faerie Fire's source reads in effects. */
val OUTLINING = ActiveEffect.Source.ofSpell(FAERIE_FIRE.id)

/** The wizard pregen's build at [level] knowing Faerie Fire as its only levelled spell. */
fun anOutliningWizardsBuild(level: Int = 1) = wizardPregen(level, levelled = listOf(FAERIE_FIRE)).built()

/** The wizard pregen as the player at [level], knowing Faerie Fire. */
fun anOutliningWizard(level: Int = 1): Actor = thePlayer(SRD_WIZARD).copy(build = anOutliningWizardsBuild(level))

/** What [caster]'s Faerie Fire, cast at [level], leaves on a creature that fails its save: its outline, then its light. */
fun outlinedBy(caster: ActorId = ActorId.PLAYER, level: Int = 1): List<ActiveEffect> =
    listOf(Modifier.Outlined, Modifier.Lit(Glow.Shining(0, 10), at = null, Spell.Level.of(level))).map {
        ActiveEffect(OUTLINING, caster, ActiveEffect.What.Changes(it), ActiveEffect.Lasts.WhileConcentrating, ActiveEffect.RunsOut(caster, 11))
    }

/** [creature] outlined by the player's Faerie Fire, cast at [level]. */
fun outlined(creature: ActorId, level: Int = 1): List<Occurrence<DndEvent>> =
    outlinedBy(level = level).map { Occurrence.Own(DndEvent.EffectAdded(creature, it)) }

/** [creature]'s Dexterity save against the wizard's Faerie Fire, rolled [natural] for a [total]. */
fun savingAgainstFaerieFire(creature: ActorId, natural: Int, total: Int): Occurrence<DndEvent> =
    Occurrence.Own(aSave(creature, Ability.Dexterity, 13, natural, total))

/** The player's Faerie Fire aimed at [square], with a slot of [slot]'s level where one is chosen. */
fun faerieFireAimedAt(square: Square, slot: Int? = null): DndFrame =
    DndFrame.CastInArea(ActorId.PLAYER, FAERIE_FIRE.id, slot?.let(Spell.Level::of), square)
