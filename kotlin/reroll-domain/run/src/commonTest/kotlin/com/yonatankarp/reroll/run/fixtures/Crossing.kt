package com.yonatankarp.reroll.run.fixtures

import com.yonatankarp.reroll.fixtures.d6.ChooseCost
import com.yonatankarp.reroll.fixtures.d6.Cost
import com.yonatankarp.reroll.fixtures.d6.D6Check
import com.yonatankarp.reroll.fixtures.d6.D6Encounter
import com.yonatankarp.reroll.fixtures.d6.D6Frame
import com.yonatankarp.reroll.fixtures.d6.D6State
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.fixtures.d6.HasLuck
import com.yonatankarp.reroll.fixtures.d6.LuckChanged
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.state.GameState
import com.yonatankarp.reroll.run.state.Happened
import com.yonatankarp.reroll.run.state.Stacked
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.story.adventure.AdventureResult
import com.yonatankarp.reroll.story.frame.StoryFrame
import com.yonatankarp.reroll.story.party.Party
import com.yonatankarp.reroll.story.scene.Choice
import com.yonatankarp.reroll.story.scene.Effects
import com.yonatankarp.reroll.story.scene.Npc
import com.yonatankarp.reroll.story.scene.ResourceId
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.Slug
import com.yonatankarp.reroll.story.scene.StoryEffect
import com.yonatankarp.reroll.story.state.StoryEvent
import com.yonatankarp.reroll.story.state.StoryState

/** A run of the crossing under the d6 system, as the tests hold it. */
internal typealias D6Run = GameState<D6State, D6Frame, ChooseCost, GainLuck>

internal fun slug(text: String) = requireNotNull(Slug.parse(text)) { "Not a slug: $text" }

internal fun sceneId(text: String) = Scene.Id(slug(text))

// The crossing: a ferry over to the shore, where the story ends. The ferryman starts well disposed and the party
// carries two coins. It names nothing of a rule system's own, so it can be played under any.
internal val crossing: Adventure<Nothing, Nothing, Nothing, Nothing> = when (
    val result = Adventure.of<Nothing, Nothing, Nothing, Nothing>(
        D6System.definition.outcomes, sceneId("ferry"), mapOf(ResourceId(slug("coin")) to 2),
        listOf(
            Scene(
                sceneId("ferry"), "The ferry waits.", emptyList(),
                listOf(Choice.Direct(null, "Cross", null, Effects(listOf(StoryEffect.Goto(sceneId("shore")))))),
            ),
            Scene(sceneId("shore"), "The far shore.", emptyList(), emptyList()),
        ),
        listOf(Npc(Npc.Id(slug("ferryman")), 1, emptyList(), null, name = "Someone", pronouns = "they/them", motive = "To get by.")),
        emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), Party(),
    )
) {
    is AdventureResult.Built -> result.adventure
    is AdventureResult.Refused -> error("The crossing does not hold together: ${result.findings}")
}

/** The crossing's story once the party has come to the ferry. */
internal fun onTheFerry(): StoryState = crossing.begin().apply(entered("ferry"))

internal fun entered(scene: String) = StoryEvent.SceneEntered(sceneId(scene))

internal fun enterScene(scene: String) = Stacked.Story(StoryFrame.EnterScene(sceneId(scene)))

/** A round of the d6 system against the foes still [remaining]. */
internal fun round(encounter: String, vararg remaining: String) =
    Stacked.System(D6Frame.Round(Encounter.Id(encounter), remaining.map(::foe)))

private fun foe(name: String): ContentId = requireNotNull(ContentId.parse("d6-base:foe/$name"))

internal fun luck(vararg luck: Pair<String, Int>) = D6State(luck.associate { (actor, by) -> ActorId(actor) to by.toLong() })

internal fun luckChanged(actor: String, by: Int) = LuckChanged(ActorId(actor), by)

internal fun ended(encounter: String, outcome: Encounter.Outcome) =
    NarrativeEvent.EncounterEnded(Encounter.Id(encounter), outcome)

internal fun own(actor: String, by: Int) = Happened.OfSystem(Occurrence.Own(luckChanged(actor, by)))

internal fun told(event: NarrativeEvent) = Happened.OfSystem(Occurrence.Told(event))

/**
 * A run of the crossing on the ferry, where the play dice stopped at [dice]: the ferry's entry waits under a round
 * against two rats, and the player has one luck. Each part can be put otherwise.
 */
internal fun aRunOnTheFerry(
    dice: RngState = RngState.fromSeed("crossing:play"),
    stack: List<Stacked<D6Frame, ChooseCost, GainLuck>> = listOf(enterScene("ferry"), round("rats", "rat", "rat")),
    story: StoryState = onTheFerry(),
    system: D6State = luck("player" to 1),
): D6Run = GameState(dice, stack, story, system)

/** The d6 system asking the player what winning through against the rats costs, built anew each time. */
internal fun theRatsCost() = Stacked.Waiting(
    Decision(
        "d6:cost:rats:d6-base:foe/rat",
        ActorId.PLAYER,
        "You win through, but at what cost?",
        listOf(Option(Cost.SpendLuck.option, "Spend your luck"), Option(Cost.TakeTime.option, "Take your time")),
        ChooseCost(Encounter.Id("rats"), listOf(foe("rat"))),
    ),
)
