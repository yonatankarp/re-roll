package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.shown.Card
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.application.port.input.shown.Shop
import com.yonatankarp.reroll.application.port.output.SystemView
import com.yonatankarp.reroll.fixtures.d6.ChooseCost
import com.yonatankarp.reroll.fixtures.d6.D6Frame
import com.yonatankarp.reroll.fixtures.d6.D6State
import com.yonatankarp.reroll.fixtures.d6.LuckChanged
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.log.Telling
import com.yonatankarp.reroll.run.turn.Pending

/**
 * A view of d6 that words, gathers and shows the party as the chronicle does, and draws its decisions too: above the
 * cost of winning through, the goblin's purse with the luck there is; the cost itself as a step of making the hero;
 * every story choice as a pedlar's stall, its purse the luck there is, each choice a ware; and the hero standing alone
 * on a duelling ground, the luck there is beside their name, whatever is waited on, luck spent played as a blow to the
 * one who spent it, and above the choices of any answer that changed the luck, by how much; a foe defeated as its going down, and luck gained as their coming under luck's favour; the cost asked with the luck there is, and the story's
 * choices asked in the story's own words.
 */
internal object Showcase : SystemView<D6State, D6Frame, ChooseCost, LuckChanged> by Chronicle {
    override fun card(pending: Pending<D6Frame, ChooseCost>, state: D6State): Card? = when (pending) {
        is Pending.OfStory -> null
        is Pending.OfSystem -> theGoblinsPurse(state.luckOfTheHero())
    }

    override fun moment(said: List<Telling.Said<D6State, LuckChanged>>, state: D6State): Card? =
        said.mapNotNull { (it.occurrence as? Occurrence.Own)?.event?.by }.takeIf { it.isNotEmpty() }?.let { theLuckChanged(it.sum()) }

    // Delegated to Chronicle, the moment while a decision waits would read Chronicle's own moment, not this one.
    override fun moment(said: List<Telling.Said<D6State, LuckChanged>>, pending: Pending<D6Frame, ChooseCost>, state: D6State): Card? =
        moment(said, state)

    override fun prompt(pending: Pending<D6Frame, ChooseCost>, state: D6State): String? = when (pending) {
        is Pending.OfStory -> null
        is Pending.OfSystem -> theCostAsked(state.luckOfTheHero())
    }

    override fun shop(pending: Pending<D6Frame, ChooseCost>, state: D6State): Shop? = when (pending) {
        is Pending.OfStory -> thePedlarsStall(state.luckOfTheHero(), pending.decision.options)
        is Pending.OfSystem -> null
    }

    override fun creation(pending: Pending<D6Frame, ChooseCost>, state: D6State): Creation? = when (pending) {
        is Pending.OfStory -> null
        is Pending.OfSystem -> theCostAsAStep(pending.decision.options)
    }

    override fun combat(pending: Pending<D6Frame, ChooseCost>, state: D6State): Combat = theDuel(state.luckOfTheHero())

    override fun cue(occurrence: Occurrence<LuckChanged>, before: D6State): Cue? = when (occurrence) {
        is Occurrence.Own -> occurrence.event.let { if (it.by < 0) theLuckSpent(it.actor, -it.by) else theLuckGained(it.actor) }
        is Occurrence.Told -> (occurrence.event as? NarrativeEvent.ActorDefeated)?.let { theFoeDrivenOff(it.actor) }
    }

    private fun D6State.luckOfTheHero(): Long = luck[ActorId.PLAYER] ?: 0L
}

/** The card of the goblin's purse, with the [luck] there is. */
internal fun theGoblinsPurse(luck: Long) = Card("The goblin's purse", Card.Icon.Coin, listOf("You have $luck luck"), "Spend it well")

/** The card of the luck the last answer changed, [by] how much. */
internal fun theLuckChanged(by: Int) = Card("Luck changed", null, listOf("By $by"), null)

/** The pedlar's stall, its purse the [luck] there is, each of [choices] a ware, leaving by the first. */
internal fun thePedlarsStall(luck: Long, choices: List<Option>) = Shop(
    "A pedlar",
    "$luck luck",
    choices.map { Shop.Ware(it.label, "A way on", "Free", null, it.id) },
    emptyList(),
    choices.first().id,
)

/** The cost of winning through as a step of making the hero, each of [costs] a card. */
internal fun theCostAsAStep(costs: List<Option>) = Creation(
    steps = listOf(Creation.Step("Cost", Creation.Step.Status.Current, null)),
    heading = "What will it cost?",
    intro = null,
    choices = costs.map { Creation.Choice(it.id, it.label, null, null, selected = false, recommended = false) },
    summary = emptyList(),
    doors = emptyList(),
    groups = emptyList(),
    steppers = null,
    hero = null,
    review = emptyList(),
    next = null,
)

/** The [luck] [actor] spent, played as a blow to them. */
internal fun theLuckSpent(actor: ActorId, luck: Int) = Cue.Hurt(actor, luck, "$luck luck spent")

/** The foe [actor] driven off, played as its going down. */
internal fun theFoeDrivenOff(actor: ActorId) = Cue.Down(actor, "${actor.value} is driven off")

/** The luck [actor] gained, played as their coming under luck's favour. */
internal fun theLuckGained(actor: ActorId) = Cue.Gained(actor, "Lucky", "Luck smiles again")

/** The hero alone on a duelling ground two squares wide, the [luck] there is beside their name. */
internal fun theDuel(luck: Long) = Combat(
    "Round 1",
    listOf(Combat.Fighter(ActorId.PLAYER, "The hero", Combat.Side.Ally, acting = true, listOf("$luck luck"), Combat.Square(0, 0), null)),
    Combat.Board(2, 1, null, emptySet(), emptyList(), emptySet()),
)

/** The cost of winning through asked with the [luck] there is. */
internal fun theCostAsked(luck: Long): String = "What will it cost, with $luck luck to spend?"
