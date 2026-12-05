package com.yonatankarp.reroll.story.fixtures

import com.yonatankarp.reroll.kernel.system.EncounterId
import com.yonatankarp.reroll.kernel.system.OutcomeKey
import com.yonatankarp.reroll.kernel.system.OutcomeName
import com.yonatankarp.reroll.kernel.system.Outcomes
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.story.adventure.AdventureResult
import com.yonatankarp.reroll.story.finding.Finding
import com.yonatankarp.reroll.story.finding.OutcomeCoveredTwice
import com.yonatankarp.reroll.story.finding.UncoveredOutcome
import com.yonatankarp.reroll.story.finding.UndeclaredOutcome
import com.yonatankarp.reroll.story.finding.UnreachableScene
import com.yonatankarp.reroll.story.fixtures.adventure
import com.yonatankarp.reroll.story.fixtures.findings
import com.yonatankarp.reroll.story.plot.Beat
import com.yonatankarp.reroll.story.plot.BeatId
import com.yonatankarp.reroll.story.plot.Bounds
import com.yonatankarp.reroll.story.plot.Choice
import com.yonatankarp.reroll.story.plot.ChoiceId
import com.yonatankarp.reroll.story.plot.Clock
import com.yonatankarp.reroll.story.plot.ClockId
import com.yonatankarp.reroll.story.plot.ClockThreshold
import com.yonatankarp.reroll.story.plot.Clue
import com.yonatankarp.reroll.story.plot.Condition
import com.yonatankarp.reroll.story.plot.Effects
import com.yonatankarp.reroll.story.plot.EncounterOutcomes
import com.yonatankarp.reroll.story.plot.Faction
import com.yonatankarp.reroll.story.plot.FactionId
import com.yonatankarp.reroll.story.plot.FlagId
import com.yonatankarp.reroll.story.plot.Npc
import com.yonatankarp.reroll.story.plot.NpcId
import com.yonatankarp.reroll.story.plot.ResourceId
import com.yonatankarp.reroll.story.plot.Scene
import com.yonatankarp.reroll.story.plot.SceneId
import com.yonatankarp.reroll.story.plot.Secret
import com.yonatankarp.reroll.story.plot.SecretId
import com.yonatankarp.reroll.story.plot.Slug
import com.yonatankarp.reroll.story.plot.StoryEffect
import com.yonatankarp.reroll.story.plot.StoryEvent
import com.yonatankarp.reroll.story.plot.StoryState
import com.yonatankarp.reroll.story.plot.Variant
import com.yonatankarp.reroll.story.plot.VariantId
import com.yonatankarp.reroll.story.plot.VariantOption

internal fun slug(text: String): Slug = requireNotNull(Slug.parse(text)) { "Not a slug: $text" }

internal fun sceneId(text: String) = SceneId(slug(text))

internal fun clockId(text: String) = ClockId(slug(text))

internal fun npcId(text: String) = NpcId(slug(text))

internal fun secretId(text: String) = SecretId(slug(text))

internal fun resourceId(text: String) = ResourceId(slug(text))

internal fun flagId(text: String) = FlagId(slug(text))

internal fun choiceId(text: String): ChoiceId = requireNotNull(ChoiceId.parse(text)) { "Not a choice id: $text" }

internal fun goto(scene: String) = StoryEffect.Goto(sceneId(scene))

internal fun setFlag(flag: String, value: Boolean = true) = StoryEffect.SetFlag(flagId(flag), value)

internal fun advance(clock: String, by: Int = 1) = StoryEffect.AdvanceClock(clockId(clock), by)

internal fun adjustAttitude(npc: String, by: Int = 1) = StoryEffect.AdjustAttitude(npcId(npc), by)

internal fun adjustResource(resource: String, by: Int = 1) =
    StoryEffect.AdjustResource(resourceId(resource), by)

internal fun start(encounter: String) = StoryEffect.StartEncounter(EncounterId(encounter))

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
    condition: Condition<Nothing>? = null,
) = Choice.Direct(id?.let(::choiceId), condition, Effects(effects.toList()))

internal fun check(
    vararg results: Pair<String, Effects<Nothing>>,
    id: String? = null,
    condition: Condition<Nothing>? = null,
) =
    Choice.Check(id?.let(::choiceId), condition, results.associate { (name, effects) -> OutcomeName(name) to effects })

/** A check whose every result leads to the attic. */
internal fun checkOf(vararg names: String) = check(*names.map { it to effects(goto("attic")) }.toTypedArray())

internal fun scene(id: String, vararg choices: Choice<Nothing, Nothing>) = Scene(sceneId(id), choices.toList())

/** Why the value could not be built, or null when it could: TypeScript's verdict, with Kotlin's own words for it. */
internal fun refusal(build: () -> Unit): String? = try {
    build()
    null
} catch (refused: IllegalArgumentException) {
    refused.message
}

internal fun clue(scene: String, text: String) = Clue(sceneId(scene), text)

internal fun npcAt(id: String, attitude: Int) = Npc(npcId(id), attitude, emptyList())

internal fun npc(id: String, vararg knows: String) = Npc(npcId(id), 0, knows.map(::secretId))

/** A clock of three steps, with a threshold at each of the first steps for the effects given. */
internal fun clock(id: String, vararg thresholds: Effects<Nothing>) =
    Clock(clockId(id), 3, thresholds.mapIndexed { index, effects -> ClockThreshold(index + 1, effects) })

internal fun faction(id: String, vararg clocks: Clock<Nothing>) = Faction(FactionId(slug(id)), clocks.toList())

/** A secret with a clue in each of these scenes. */
internal fun secret(id: String, vararg clueScenes: String) =
    Secret(secretId(id), clueScenes.map { Clue(sceneId(it), "A clue to the $id") })

internal fun variantId(text: String) = VariantId(slug(text))

internal fun variant(id: String, vararg options: Effects<Nothing>) =
    Variant(variantId(id), options.map { VariantOption(1, it) })

internal fun beatId(text: String) = BeatId(slug(text))

internal fun beat(id: String, scene: String, condition: Condition<Nothing>? = null) =
    Beat(beatId(id), sceneId(scene), condition, 1)

internal fun encounter(
    id: String,
    onVictory: Effects<Nothing>? = null,
    onDefeat: Effects<Nothing>? = null,
    onFlee: Effects<Nothing>? = null,
) = EncounterOutcomes(EncounterId(id), onVictory, onDefeat, onFlee)

private fun keys(vararg names: String) = names.map(::OutcomeKey)

/** The outcomes of the d6 fixture system (tests/fixtures/system-d6). */
internal val D6 = Outcomes(keys("hit", "mixed", "miss"), mapOf(OutcomeName("notMiss") to keys("hit", "mixed")))

/** The hall, with these choices and then one to the attic and one to the cellar, which both end the story. */
internal fun hallWith(vararg choices: Choice<Nothing, Nothing>) =
    listOf(scene("hall", *choices, choice(goto("attic")), choice(goto("cellar"))), scene("attic"), scene("cellar"))

// The world of oracle-story6.ts. The names each kind knows are disjoint, so looking a name up among the wrong
// kind's never finds it. Gold starts at 0: a resource the party has none of is still one the adventure declares.
internal fun adventure(
    startScene: String = "hall",
    resources: Map<String, Int> = mapOf("gold" to 0, "food" to 2, "oil" to 3),
    scenes: List<Scene<Nothing, Nothing>> = hallWith(),
    npcs: List<Npc> = listOf(npc("hale"), npc("finch"), npc("crow")),
    factions: List<Faction<Nothing>> =
        listOf(faction("house", clock("dread"), clock("tide")), faction("sea", clock("dusk"))),
    secrets: List<Secret> = listOf("letter", "knock", "well").map { secret(it, "hall", "attic") },
    variants: List<Variant<Nothing>> = emptyList(),
    beats: List<Beat<Nothing>> = emptyList(),
    encounters: List<EncounterOutcomes<Nothing>> = listOf(encounter("rats"), encounter("ghost"), encounter("mob")),
    outcomes: Outcomes = D6,
) = Adventure.of(
    outcomes, sceneId(startScene), resources.mapKeys { resourceId(it.key) }, scenes, npcs, factions, secrets,
    variants, beats, encounters,
)

/** What kept the adventure from being built, or null when it was. */
internal fun findings(result: AdventureResult<*, *>): List<Finding>? = when (result) {
    is AdventureResult.Built -> null
    is AdventureResult.Refused -> result.findings
}

internal fun <E : SystemEffect, P : SystemPredicate> built(result: AdventureResult<E, P>): Adventure<E, P> =
    when (result) {
        is AdventureResult.Built -> result.adventure
        is AdventureResult.Refused -> error("Not an adventure: ${result.findings}")
    }

internal fun undeclared(name: String, scene: String = "hall") = UndeclaredOutcome(sceneId(scene), OutcomeName(name))

internal fun uncovered(outcome: String, scene: String = "hall") = UncoveredOutcome(sceneId(scene), OutcomeKey(outcome))

internal fun twice(outcome: String, scene: String = "hall") = OutcomeCoveredTwice(sceneId(scene), OutcomeKey(outcome))

internal fun unreachable(scene: String) = UnreachableScene(sceneId(scene))

/** The story an adventure with these NPCs and resources begins with. */
internal fun storyOf(npcs: List<Npc>, resources: Map<String, Int>): StoryState = built(
    Adventure.of(
        D6, sceneId("hall"), resources.mapKeys { resourceId(it.key) }, listOf(scene("hall")), npcs, emptyList(),
        emptyList(), emptyList(), emptyList(), emptyList(),
    ),
).begin()

internal fun entered(scene: String) = StoryEvent.SceneEntered(sceneId(scene))

internal fun flagSet(flag: String, value: Boolean) = StoryEvent.FlagSet(flagId(flag), value)

internal fun clockAdvanced(clock: String, value: Int) = StoryEvent.ClockAdvanced(clockId(clock), value)

internal fun attitudeAdjusted(npc: String, value: Int) = StoryEvent.AttitudeAdjusted(npcId(npc), value)

internal fun resourceAdjusted(resource: String, value: Int) = StoryEvent.ResourceAdjusted(resourceId(resource), value)

internal fun secretRevealed(secret: String) = StoryEvent.SecretRevealed(secretId(secret))

internal fun clueRevealed(secret: String, text: String) = StoryEvent.ClueRevealed(secretId(secret), text)

internal fun StoryState.after(vararg events: StoryEvent): StoryState =
    events.fold(this) { story, event -> story.apply(event) }

// The two stories of oracle-story5.ts, the busy one with a secret out as well (oracle-story7.ts). No name of the
// opening is in sorted order, and busy has every part of the story away from where it began.
internal fun opening(): StoryState =
    storyOf(listOf(npcAt("hale", 2), npcAt("finch", -1), npcAt("crow", 0)), mapOf("gold" to 0, "food" to 2, "oil" to 3))

internal fun busy(): StoryState = opening().after(*becomingBusy())

internal fun becomingBusy(): Array<StoryEvent> = arrayOf(
    entered("hall"), entered("attic"), entered("hall"), flagSet("lit", true), clockAdvanced("dread", 2),
    attitudeAdjusted("crow", 5), resourceAdjusted("oil", 1), secretRevealed("knock"),
)
