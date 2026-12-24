package com.yonatankarp.reroll.dnd.view

import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.ROADSIDE_FIGHT
import com.yonatankarp.reroll.dnd.system.SRD_FIGHTER
import com.yonatankarp.reroll.dnd.system.SRD_RULEBOOK
import com.yonatankarp.reroll.dnd.system.aRunAs
import com.yonatankarp.reroll.dnd.system.fighting
import com.yonatankarp.reroll.dnd.system.player
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence

// The view over the SRD rules the D&D tests play, named as the shipped files name things, and the run it is mostly
// shown at: Hollis Brand, the fighter pregen, at the start of the roadside fight against two goblin warriors.

val THE_VIEW = DndView(SRD_RULEBOOK, ShippedWords)

/** The player as the fighter pregen, Hollis Brand, before any fight. */
val HOLLIS_CHOSEN: DndState = aRunAs(SRD_FIGHTER)

/** Hollis at the start of the roadside fight, against Goblin Warrior 1 and Goblin Warrior 2. */
val THE_ROADSIDE: DndState = HOLLIS_CHOSEN.fighting(ROADSIDE_FIGHT, "start-0")

/** The line the view tells for [event] in the run [before] it. */
fun told(event: DndEvent, before: DndState = THE_ROADSIDE): String? = THE_VIEW.line(Occurrence.Own(event), before)

/** The line the view tells for the shared [event] in the run [before] it. */
fun told(event: NarrativeEvent, before: DndState = THE_ROADSIDE): String? =
    THE_VIEW.line(Occurrence.Told(event), before)

/** An effect from [source] on a creature, left by the player, until something ends it. */
fun anEffect(source: String, what: ActiveEffect.What) =
    ActiveEffect(ActiveEffect.Source.of(source), ActorId.PLAYER, what, ActiveEffect.Lasts.UntilEnded)

/**
 * [this] run with the player at [hp] Hit Points, with Death Saving Throws of [successes] and [failures], [exhaustion]
 * levels, the [effects] on it, the spell it is [concentratingOn], its [build], the [pregen] it was chosen as, whether
 * it has [heroicInspiration] and what it carries ([inventory]), and otherwise as it was.
 */
fun DndState.withHollis(
    hp: Int = player.hp,
    successes: Int = 0,
    failures: Int = 0,
    exhaustion: Int = 0,
    effects: List<ActiveEffect> = emptyList(),
    concentratingOn: String? = null,
    build: CharacterBuild? = player.build,
    heroicInspiration: Boolean = player.heroicInspiration,
    pregen: Pregen.Id? = player.pregen,
    inventory: Actor.Inventory = player.inventory,
): DndState {
    val hollis = player
    val changed = Actor(
        hollis.id, hollis.side, hp, hollis.tempHp, Actor.DeathSaves(successes, failures), effects,
        Actor.Exhaustion.of(exhaustion), hollis.budget, hollis.usedThisTurn, hollis.spent, inventory,
        build, heroicInspiration, hollis.monster, concentratingOn?.let(ActiveEffect.Source::of), pregen,
    )
    return DndState(actors.values.map { if (it.id == ActorId.PLAYER) changed else it }, gold, difficulty, combat)
}

/** [this] sheet as it is seen at a glance: its titles, the figures kept in view and its tags, without its sections. */
fun Sheet.atAGlance(): Sheet = Sheet(actor, title, subtitle, summary, tags)

/** [this] party's sheets each as seen at a glance. */
fun List<Sheet>.atAGlance(): List<Sheet> = map { it.atAGlance() }
