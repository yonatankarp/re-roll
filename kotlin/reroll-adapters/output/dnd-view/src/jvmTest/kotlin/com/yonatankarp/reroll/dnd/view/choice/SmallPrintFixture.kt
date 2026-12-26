package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.clericPregen
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.ROADSIDE_FIGHT
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_1
import com.yonatankarp.reroll.dnd.system.SRD_CLERIC
import com.yonatankarp.reroll.dnd.system.SRD_WIZARD
import com.yonatankarp.reroll.dnd.system.TurnChoice
import com.yonatankarp.reroll.dnd.system.aRunAs
import com.yonatankarp.reroll.dnd.system.fighting
import com.yonatankarp.reroll.dnd.view.DndView
import com.yonatankarp.reroll.dnd.view.SHIPPED_TEXTS
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.dnd.view.THE_ROADSIDE
import com.yonatankarp.reroll.dnd.view.withHollis
import com.yonatankarp.reroll.kernel.actor.ActorId

// The small print under the options of a turn at the roadside: Hollis Brand's, Dara Wynn's and Corin Vale's, each
// at the start of the fight and at the level said, grown from the pregen's own first level.

/** A goblin at the roadside as an unhurt target looks. */
val UNHURT_GOBLIN = TurnChoice.Use.Looks.Hurt(Wounds.Unhurt)

/** Hollis swinging the longsword at the first goblin, an attack any turn of Hollis's can offer. */
val HOLLIS_SWINGS = TurnChoice.Use(KnownAction.Id.Wielded(srdItem("longsword")), ROADSIDE_GOBLIN_1, UNHURT_GOBLIN)

/** Dara Wynn, the cleric pregen, at the start of the roadside fight at [level]. */
fun daraAtTheRoadside(level: Int = 1): DndState = aRunAs(SRD_CLERIC).fighting(ROADSIDE_FIGHT, "start-0")
    .withBuild(clericPregen(level).built())

/** Corin Vale, the wizard pregen, at the start of the roadside fight at [level]. */
fun corinAtTheRoadside(level: Int = 1): DndState = aRunAs(SRD_WIZARD).fighting(ROADSIDE_FIGHT, "start-0")
    .withBuild(wizardPregen(level).built())

/** [this] run with the player's character grown or changed to [build]. */
fun DndState.withBuild(build: CharacterBuild): DndState = withHollis(build = build)

/**
 * The small print [view] (the shipped content's unless said) gives [choice] in the player's turn in [state], Hollis's at
 * the roadside unless said, drawn beside an attack so that the turn is grouped.
 */
fun smallPrintOf(choice: TurnChoice, state: DndState = THE_ROADSIDE, view: DndView = THE_VIEW): String? =
    drawn(HOLLIS_SWINGS, choice, state = state, view = view).flatMap { it.choices }.single { it.option == choice.option.id }
        .detail

/**
 * The columns [view] (the shipped content's unless said) gives [choice] in [actor]'s turn in [state], Hollis's at the
 * roadside unless said.
 */
fun figuresOf(
    choice: TurnChoice,
    state: DndState = THE_ROADSIDE,
    view: DndView = THE_VIEW,
    actor: ActorId = ActorId.PLAYER,
): ChoiceGroup.Choice.Figures? =
    drawn(choice, actor = actor, state = state, view = view).flatMap { it.choices }.single { it.option == choice.option.id }.figures

/** What [entry] says of itself in the shipped content. */
fun textOf(entry: String): String = SHIPPED_TEXTS.getValue(entry)
