package com.yonatankarp.reroll.story.fixtures

import com.yonatankarp.reroll.fixtures.d6.D6Check
import com.yonatankarp.reroll.fixtures.d6.D6Encounter
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.fixtures.d6.Risk
import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.story.adventure.AdventureResult
import com.yonatankarp.reroll.story.finding.Finding
import com.yonatankarp.reroll.story.finding.OutcomeCoveredTwice
import com.yonatankarp.reroll.story.finding.UncoveredOutcome
import com.yonatankarp.reroll.story.finding.UndeclaredOutcome
import com.yonatankarp.reroll.story.finding.UnreachableScene
import com.yonatankarp.reroll.story.party.Party
import com.yonatankarp.reroll.story.scene.Beat
import com.yonatankarp.reroll.story.scene.Bounds
import com.yonatankarp.reroll.story.scene.Choice
import com.yonatankarp.reroll.story.scene.Clock
import com.yonatankarp.reroll.story.scene.Clue
import com.yonatankarp.reroll.story.scene.Condition
import com.yonatankarp.reroll.story.scene.Effects
import com.yonatankarp.reroll.story.scene.EncounterOutcomes
import com.yonatankarp.reroll.story.scene.Faction
import com.yonatankarp.reroll.story.scene.FlagId
import com.yonatankarp.reroll.story.scene.Npc
import com.yonatankarp.reroll.story.scene.ResourceId
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.Secret
import com.yonatankarp.reroll.story.scene.Slug
import com.yonatankarp.reroll.story.scene.StoryEffect
import com.yonatankarp.reroll.story.scene.Variant
import com.yonatankarp.reroll.story.state.StoryEvent
import com.yonatankarp.reroll.story.state.StoryState

internal fun slug(text: String): Slug = requireNotNull(Slug.parse(text)) { "Not a slug: $text" }

internal fun sceneId(text: String) = Scene.Id(slug(text))

internal fun clockId(text: String) = Clock.Id(slug(text))

internal fun npcId(text: String) = Npc.Id(slug(text))

internal fun secretId(text: String) = Secret.Id(slug(text))

internal fun resourceId(text: String) = ResourceId(slug(text))

internal fun flagId(text: String) = FlagId(slug(text))

internal fun choiceId(text: String): Choice.Id = requireNotNull(Choice.Id.parse(text)) { "Not a choice id: $text" }

internal fun goto(scene: String) = StoryEffect.Goto(sceneId(scene))

internal fun setFlag(flag: String, value: Boolean = true) = StoryEffect.SetFlag(flagId(flag), value)

internal fun advance(clock: String, by: Int = 1) = StoryEffect.AdvanceClock(clockId(clock), by)

internal fun adjustAttitude(npc: String, by: Int = 1) = StoryEffect.AdjustAttitude(npcId(npc), by)

internal fun adjustResource(resource: String, by: Int = 1) =
    StoryEffect.AdjustResource(resourceId(resource), by)

internal fun start(encounter: String) = StoryEffect.StartEncounter(Encounter.Id(encounter))

internal fun reveal(secret: String) = StoryEffect.Reveal(secretId(secret))

internal fun <E : SystemEffect> system(effect: E) = StoryEffect.System(effect)

internal fun <E : SystemEffect> effects(vararg effects: StoryEffect<E>) = Effects(effects.toList())

internal fun visited(scene: String, atLeast: Int = 1) = Condition.Visited(sceneId(scene), atLeast)

internal fun flagIs(flag: String, expected: Boolean = true) = Condition.Flag(flagId(flag), expected)

internal fun clockAt(clock: String, bounds: Bounds = Bounds.AtLeast(1)) = Condition.Clock(clockId(clock), bounds)

internal fun attitude(npc: String, bounds: Bounds = Bounds.AtLeast(1)) = Condition.Attitude(npcId(npc), bounds)

internal fun resourceAt(resource: String, bounds: Bounds = Bounds.AtLeast(1)) =
    Condition.Resource(resourceId(resource), bounds)

internal fun <E : SystemEffect> choice(
    vararg effects: StoryEffect<E>,
    id: String? = null,
    label: String = "Go on",
    condition: Condition<Nothing>? = null,
) = Choice.Direct(id?.let(::choiceId), label, condition, Effects(effects.toList()))

internal fun check(
    vararg results: Pair<String, Effects<Nothing>>,
    id: String? = null,
    label: String = "Try it",
    condition: Condition<Nothing>? = null,
) =
    Choice.Check(
        id?.let(::choiceId), label, condition, D6Check(Risk.Low),
        results.associate { (name, effects) -> Outcomes.Name(name) to effects },
    )

/** A check whose every result leads to the attic. */
internal fun checkOf(vararg names: String) = check(*names.map { it to effects(goto("attic")) }.toTypedArray())

internal fun scene(id: String, vararg choices: Choice<Nothing, Nothing, D6Check>) =
    Scene(sceneId(id), "A room", emptyList(), choices.toList())

/** Why the value could not be built, or null when it could. */
internal fun refusal(build: () -> Unit): String? = try {
    build()
    null
} catch (refused: IllegalArgumentException) {
    refused.message
}

internal fun clue(scene: String, text: String) = Clue(sceneId(scene), text)

internal fun npcAt(id: String, attitude: Int) = Npc(npcId(id), attitude, emptyList(), null, name = "Someone", pronouns = "they/them", motive = "To get by.")

internal fun npc(id: String, vararg knows: String) = Npc(npcId(id), 0, knows.map(::secretId), null, name = "Someone", pronouns = "they/them", motive = "To get by.")

/** A clock of three steps, with a threshold at each of the first steps for the effects given. */
internal fun clock(id: String, vararg thresholds: Effects<Nothing>) =
    Clock(clockId(id), 3, thresholds.mapIndexed { index, effects -> Clock.Threshold(index + 1, effects) }, label = "A count")

internal fun <E : SystemEffect> faction(id: String, vararg clocks: Clock<E>) =
    Faction(Faction.Id(slug(id)), clocks.toList(), name = "A side", goal = "To have its way.")

/** A secret with a clue in each of these scenes. */
internal fun secret(id: String, vararg clueScenes: String) =
    Secret(secretId(id), clueScenes.map { Clue(sceneId(it), "A clue to the $id") }, truth = "What is so.")

internal fun variantId(text: String) = Variant.Id(slug(text))

internal fun variant(id: String, vararg options: Effects<Nothing>) =
    Variant(variantId(id), options.map { Variant.Option(1, it) })

internal fun beatId(text: String) = Beat.Id(slug(text))

internal fun beat(id: String, scene: String, condition: Condition<Nothing>? = null) =
    Beat(beatId(id), sceneId(scene), condition, 1)

/** An encounter as the d6 fixture system holds one, against a single foe. */
internal fun d6Encounter(id: String, foe: String = "goblin") =
    D6Encounter(Encounter.Id(id), listOf(requireNotNull(ContentId.parse("d6-base:foe/$foe"))))

internal fun encounter(
    id: String,
    onVictory: Effects<Nothing>? = null,
    onDefeat: Effects<Nothing>? = null,
    onFlee: Effects<Nothing>? = null,
) = EncounterOutcomes(d6Encounter(id), onVictory, onDefeat, onFlee)

/** No encounters, for an adventure of the d6 system's that has none. */
internal val NO_ENCOUNTERS: List<EncounterOutcomes<Nothing, D6Encounter>> = emptyList()

/** The outcomes of the d6 fixture system. */
internal val D6: Outcomes = D6System.definition.outcomes

/** The hall, with these choices and then one to the attic and one to the cellar, which both end the story. */
internal fun hallWith(vararg choices: Choice<Nothing, Nothing, D6Check>) =
    listOf(scene("hall", *choices, choice(goto("attic")), choice(goto("cellar"))), scene("attic"), scene("cellar"))

// The world the adventures of these tests are built in. The names each kind knows are disjoint, so looking a name up
// among the wrong kind's never finds it. Gold starts at 0: a resource the party has none of is still one the
// adventure declares.
internal fun adventure(
    startScene: String = "hall",
    resources: Map<String, Int> = mapOf("gold" to 0, "food" to 2, "oil" to 3),
    scenes: List<Scene<Nothing, Nothing, D6Check>> = hallWith(),
    npcs: List<Npc> = listOf(npc("hale"), npc("finch"), npc("crow")),
    factions: List<Faction<Nothing>> =
        listOf(faction("house", clock("dread"), clock("tide")), faction("sea", clock("dusk"))),
    secrets: List<Secret> = listOf("letter", "knock", "well").map { secret(it, "hall", "attic") },
    variants: List<Variant<Nothing>> = emptyList(),
    beats: List<Beat<Nothing>> = emptyList(),
    encounters: List<EncounterOutcomes<Nothing, D6Encounter>> =
        listOf(encounter("rats"), encounter("ghost"), encounter("mob")),
    outcomes: Outcomes = D6,
    party: Party = Party(),
    pins: List<Adventure.Pin> = emptyList(),
) = Adventure.of(
    outcomes, sceneId(startScene), resources.mapKeys { resourceId(it.key) }, scenes, npcs, factions, secrets,
    variants, beats, encounters, party, pins,
)

/** What kept the adventure from being built, or null when it was. */
internal fun findings(result: AdventureResult<*, *, *, *>): List<Finding>? = when (result) {
    is AdventureResult.Built -> null
    is AdventureResult.Refused -> result.findings
}

internal fun <E : SystemEffect, P : SystemPredicate, C : Check, N : Encounter> built(
    result: AdventureResult<E, P, C, N>,
): Adventure<E, P, C, N> = when (result) {
    is AdventureResult.Built -> result.adventure
    is AdventureResult.Refused -> error("Not an adventure: ${result.findings}")
}

internal fun undeclared(name: String, scene: String = "hall") = UndeclaredOutcome(sceneId(scene), Outcomes.Name(name))

internal fun uncovered(outcome: String, scene: String = "hall") =
    UncoveredOutcome(sceneId(scene), Outcomes.Key(outcome))

internal fun twice(outcome: String, scene: String = "hall") = OutcomeCoveredTwice(sceneId(scene), Outcomes.Key(outcome))

internal fun unreachable(scene: String) = UnreachableScene(sceneId(scene))

/** The story an adventure with these NPCs and resources begins with. */
internal fun storyOf(npcs: List<Npc>, resources: Map<String, Int>): StoryState = built(
    Adventure.of(
        D6, sceneId("hall"), resources.mapKeys { resourceId(it.key) }, listOf(scene("hall")), npcs, emptyList(),
        emptyList(), emptyList(), emptyList(), NO_ENCOUNTERS,
        Party(),
    ),
).begin()

internal fun entered(scene: String) = StoryEvent.SceneEntered(sceneId(scene))

internal fun flagSet(flag: String, value: Boolean) = StoryEvent.FlagSet(flagId(flag), value)

internal fun clockAdvanced(clock: String, value: Int) = StoryEvent.ClockAdvanced(clockId(clock), value)

internal fun attitudeAdjusted(npc: String, value: Int) = StoryEvent.AttitudeAdjusted(npcId(npc), value)

internal fun resourceAdjusted(resource: String, value: Int) = StoryEvent.ResourceAdjusted(resourceId(resource), value)

internal fun secretRevealed(secret: String) = StoryEvent.SecretRevealed(secretId(secret))

internal fun clueRevealed(secret: String, text: String) = StoryEvent.ClueRevealed(secretId(secret), text)

internal fun beatFired(beat: String) = StoryEvent.BeatFired(beatId(beat))

internal fun checkResolved(outcome: String) = StoryEvent.CheckResolved(Outcomes.Key(outcome))

/** The rule system telling of a GM opportunity, as a result lists it. */
internal val GM_OPPORTUNITY = Occurrence.Told(NarrativeEvent.GmOpportunity)

/** The rule system telling that an encounter started, as a result lists it. */
internal fun encounterStarted(encounter: String) =
    Occurrence.Told(NarrativeEvent.EncounterStarted(Encounter.Id(encounter)))

/** The rule system telling that an encounter ended, as a result lists it. */
internal fun toldEnded(encounter: String, outcome: Encounter.Outcome) =
    Occurrence.Told(encounterEnded(encounter, outcome))

internal fun encounterEnded(encounter: String, outcome: Encounter.Outcome) =
    NarrativeEvent.EncounterEnded(Encounter.Id(encounter), outcome)

/**
 * One thing that happened in a run a test plays, the story's or the rule system's, so that one list has both in the
 * order they happened.
 */
internal sealed interface Logged {
    data class Story(val event: StoryEvent) : Logged

    data class System(val occurrence: Occurrence<SystemEvent>) : Logged
}

internal fun log(vararg events: StoryEvent): List<Logged> = events.map(Logged::Story)

internal fun log(vararg occurrences: Occurrence<SystemEvent>): List<Logged> = occurrences.map(Logged::System)

/**
 * The story after everything in [events] that a story folds, as the run's loop will fold them: its own events, and
 * the end of an encounter.
 */
internal fun StoryState.afterAll(events: List<Logged>): StoryState = events.fold(this) { story, logged ->
    when (logged) {
        is Logged.Story -> story.apply(logged.event)
        is Logged.System -> when (val occurrence = logged.occurrence) {
            is Occurrence.Own -> story
            is Occurrence.Told -> when (val told = occurrence.event) {
                is NarrativeEvent.EncounterEnded -> story.apply(told)
                is NarrativeEvent.ActorDefeated, is NarrativeEvent.ActorDowned, is NarrativeEvent.EncounterStarted,
                NarrativeEvent.GmOpportunity, is NarrativeEvent.LevelGained, NarrativeEvent.PartyDefeated,
                -> story
            }
        }
    }
}

internal fun StoryState.after(vararg events: StoryEvent): StoryState =
    events.fold(this) { story, event -> story.apply(event) }

// Two stories, an opening and a busy one, the busy one with a secret out, a beat fired and an encounter fled. No
// name of the opening is in sorted order, and busy has every part of the story away from where it began.
internal fun opening(): StoryState =
    storyOf(listOf(npcAt("hale", 2), npcAt("finch", -1), npcAt("crow", 0)), mapOf("gold" to 0, "food" to 2, "oil" to 3))

internal fun busy(): StoryState =
    opening().after(*becomingBusy(), beatFired("toll")).apply(encounterEnded("mob", Encounter.Outcome.Flee))

internal fun becomingBusy(): Array<StoryEvent> = arrayOf(
    entered("hall"), entered("attic"), entered("hall"), flagSet("lit", true), clockAdvanced("dread", 2),
    attitudeAdjusted("crow", 5), resourceAdjusted("oil", 1), secretRevealed("knock"),
)
