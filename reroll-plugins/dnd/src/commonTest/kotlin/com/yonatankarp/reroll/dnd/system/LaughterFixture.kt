package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.HIDEOUS_LAUGHTER
import com.yonatankarp.reroll.dnd.spellcasting.SLEEP
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence

// Hideous Laughter: a level 1 spell of 30 feet whose foe makes a Wisdom save against the caster's spell save DC (13 for
// the wizard at level 1; a goblin warrior adds -1) or is Prone and Incapacitated while the caster concentrates, a minute
// at most, saving again at the end of each of its turns and, with Advantage, whenever damage hurts it; a success ends
// both. The wizard knowing it and Sleep on 5,5, a goblin 20 feet north on 5,1 and another on 9,1.

const val HIDEOUS_LAUGHTER_KEY = "spell:srd52:spell/hideous-laughter"

/** Hideous Laughter as the source of what it leaves. */
val LAUGHING: ActiveEffect.Source = ActiveEffect.Source.of(HIDEOUS_LAUGHTER_KEY)

/** The wizard pregen at level 1 knowing Hideous Laughter and Sleep for its levelled spells. */
fun aLaughingWizard(): Actor = thePlayer(SRD_WIZARD).copy(build = wizardPregen(1, listOf(HIDEOUS_LAUGHTER, SLEEP)).built())

/** The [wizard] on 5,5 facing [goblin] on 5,1 and [other] on 9,1, on [whose] turn. */
fun theWizardFacingAGoblin(
    wizard: Actor = aLaughingWizard(),
    goblin: Actor = aGoblin(),
    other: Actor = aGoblin(GOBLIN_2),
    whose: ActorId = ActorId.PLAYER,
): DndState = anArena(wizard to Square(5, 5), goblin to Square(5, 1), other to Square(9, 1)).atTurnOf(whose)

/** The player casting Hideous Laughter at the goblin. */
val LAUGHTER_AT_THE_GOBLIN: DndFrame = castingAt(HIDEOUS_LAUGHTER.id, GOBLIN)

/** What a failed save against the level 1 wizard's Hideous Laughter leaves: [condition] until a minute on from the first round. */
fun laughing(condition: Condition, caster: ActorId = ActorId.PLAYER) = ActiveEffect(
    LAUGHING, caster, ActiveEffect.What.Has(condition), ActiveEffect.Lasts.WhileConcentrating,
    ActiveEffect.RunsOut(caster, 11), repeats = ActiveEffect.RepeatedSave(Ability.Wisdom, Dc.of(13)), savesOnDamage = true,
)

/** Both conditions of Hideous Laughter, Prone first. */
val LAUGHING_FIT: List<ActiveEffect> = listOf(laughing(Condition.Prone), laughing(Condition.Incapacitated))

/** A goblin warrior on [hp] laughing under the wizard's Hideous Laughter. */
fun aLaughingGoblin(hp: Int = 10): Actor = aGoblin(hp = hp, effects = LAUGHING_FIT)

/** The goblin falling into its fit: Prone, then Incapacitated. */
val FALLING_INTO_A_FIT: List<Occurrence<DndEvent>> = LAUGHING_FIT.map { Occurrence.Own(DndEvent.EffectAdded(GOBLIN, it)) }

/** The goblin's Wisdom save against the wizard's Hideous Laughter, rolled [natural] for a [total]. */
fun theGoblinSavingAgainstLaughter(natural: Int, total: Int, setAside: Int? = null): Occurrence<DndEvent> =
    Occurrence.Own(aSave(GOBLIN, Ability.Wisdom, 13, natural, total, setAside = setAside))

/** The goblin's fit ending. */
val THE_FIT_ENDING: Occurrence<DndEvent> = Occurrence.Own(DndEvent.EffectEnded(GOBLIN, LAUGHING, ActorId.PLAYER))

/** The player beginning to concentrate on Hideous Laughter. */
val CONCENTRATING_ON_LAUGHTER: Occurrence<DndEvent> = Occurrence.Own(DndEvent.ConcentrationStarted(ActorId.PLAYER, LAUGHING))

/** The wizard's dagger hitting the goblin, not critically. */
val THE_DAGGER_HITS_THE_GOBLIN: DndFrame = DndFrame.ApplyHit(ActorId.PLAYER, DAGGER, GOBLIN, critical = false, edge = Edge.None, slot = null)

/** What casting Hideous Laughter spends of the player's turn, as any level 1 spell: its action, the slot and the turn's slot. */
val LAUGHTER_PAID: List<Occurrence<DndEvent>> = SLEEP_PAID
