package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.shown.Card
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.application.port.input.shown.Shop
import com.yonatankarp.reroll.application.port.output.SystemView
import com.yonatankarp.reroll.fixtures.d6.ChooseCost
import com.yonatankarp.reroll.fixtures.d6.D6Frame
import com.yonatankarp.reroll.fixtures.d6.D6State
import com.yonatankarp.reroll.fixtures.d6.LuckChanged
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.run.turn.Pending

/**
 * A view of d6 that words, gathers and shows the party as the chronicle does, and draws its decisions too: above the
 * cost of winning through, the goblin's purse with the luck there is; the cost itself as a step of making the hero;
 * and every story choice as a pedlar's stall, its purse the luck there is, each choice a ware.
 */
internal object Showcase : SystemView<D6State, D6Frame, ChooseCost, LuckChanged> by Chronicle {
    override fun card(pending: Pending<D6Frame, ChooseCost>, state: D6State): Card? = when (pending) {
        is Pending.OfStory -> null
        is Pending.OfSystem -> theGoblinsPurse(state.luckOfTheHero())
    }

    override fun shop(pending: Pending<D6Frame, ChooseCost>, state: D6State): Shop? = when (pending) {
        is Pending.OfStory -> thePedlarsStall(state.luckOfTheHero(), pending.decision.options)
        is Pending.OfSystem -> null
    }

    override fun creation(pending: Pending<D6Frame, ChooseCost>, state: D6State): Creation? = when (pending) {
        is Pending.OfStory -> null
        is Pending.OfSystem -> theCostAsAStep(pending.decision.options)
    }

    private fun D6State.luckOfTheHero(): Long = luck[ActorId.PLAYER] ?: 0L
}

/** The card of the goblin's purse, with the [luck] there is. */
internal fun theGoblinsPurse(luck: Long) = Card("The goblin's purse", Card.Icon.Coin, listOf("You have $luck luck"), "Spend it well")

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
    layout = Creation.Layout.Cards,
    choices = costs.map { Creation.Choice(it.id, it.label, null, null, selected = false, recommended = false) },
    summary = emptyList(),
    doors = emptyList(),
    groups = emptyList(),
    steppers = null,
    hero = null,
    review = emptyList(),
    next = null,
)
