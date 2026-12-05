package com.yonatankarp.reroll.story

import com.yonatankarp.reroll.kernel.system.EncounterId

internal fun slug(text: String): Slug = requireNotNull(Slug.parse(text)) { "Not a slug: $text" }

internal fun sceneId(text: String) = SceneId(slug(text))

internal fun clockId(text: String) = ClockId(slug(text))

internal fun npcId(text: String) = NpcId(slug(text))

internal fun secretId(text: String) = SecretId(slug(text))

internal fun resourceId(text: String) = ResourceId(slug(text))

internal fun flagId(text: String) = FlagId(slug(text))

internal fun choiceId(text: String): ChoiceId = requireNotNull(ChoiceId.parse(text)) { "Not a choice id: $text" }

internal fun goto(scene: String) = StoryEffect.Goto(sceneId(scene))

internal fun advance(clock: String) = StoryEffect.AdvanceClock(clockId(clock), 1)

internal fun adjustAttitude(npc: String) = StoryEffect.AdjustAttitude(npcId(npc))

internal fun adjustResource(resource: String) = StoryEffect.AdjustResource(resourceId(resource))

internal fun start(encounter: String) = StoryEffect.StartEncounter(EncounterId(encounter))

internal fun reveal(secret: String) = StoryEffect.Reveal(secretId(secret))

internal fun effects(vararg effects: StoryEffect) = Effects(effects.toList())

internal fun visited(scene: String, atLeast: Int = 1) = Condition.Visited(sceneId(scene), atLeast)

internal fun flagIs(flag: String, expected: Boolean = true) = Condition.Flag(flagId(flag), expected)

internal fun clockAt(clock: String, bounds: Bounds = Bounds.AtLeast(1)) = Condition.Clock(clockId(clock), bounds)

internal fun attitude(npc: String, bounds: Bounds = Bounds.AtLeast(1)) = Condition.Attitude(npcId(npc), bounds)

internal fun resourceAt(resource: String, bounds: Bounds = Bounds.AtLeast(1)) =
    Condition.Resource(resourceId(resource), bounds)

internal fun choice(vararg effects: StoryEffect, id: String? = null, condition: Condition? = null) =
    Choice(id?.let(::choiceId), condition, Effects(effects.toList()))

internal fun scene(id: String, vararg choices: Choice) = Scene(sceneId(id), choices.toList())

/** Why the value could not be built, or null when it could: TypeScript's verdict, with Kotlin's own words for it. */
internal fun refusal(build: () -> Unit): String? = try {
    build()
    null
} catch (refused: IllegalArgumentException) {
    refused.message
}

internal fun npcAt(id: String, attitude: Int) = Npc(npcId(id), attitude, emptyList())

internal fun built(result: AdventureResult): Adventure = when (result) {
    is AdventureResult.Built -> result.adventure
    is AdventureResult.Refused -> error("Not an adventure: ${result.findings}")
}

/** The story an adventure with these NPCs and resources begins with. */
internal fun storyOf(npcs: List<Npc>, resources: Map<String, Int>): StoryState = built(
    Adventure.of(
        sceneId("hall"), resources.mapKeys { resourceId(it.key) }, listOf(scene("hall")), npcs, emptyList(),
        emptyList(), emptyList(), emptyList(), emptyList(),
    ),
).begin()

internal fun entered(scene: String) = StoryEvent.SceneEntered(sceneId(scene))

internal fun flagSet(flag: String, value: Boolean) = StoryEvent.FlagSet(flagId(flag), value)

internal fun clockAdvanced(clock: String, value: Int) = StoryEvent.ClockAdvanced(clockId(clock), value)

internal fun attitudeAdjusted(npc: String, value: Int) = StoryEvent.AttitudeAdjusted(npcId(npc), value)

internal fun resourceAdjusted(resource: String, value: Int) = StoryEvent.ResourceAdjusted(resourceId(resource), value)

internal fun secretRevealed(secret: String) = StoryEvent.SecretRevealed(secretId(secret))

internal fun StoryState.after(vararg events: StoryEvent): StoryState =
    events.fold(this) { story, event -> story.apply(event) }

// The two stories of oracle-story5.ts. No name of the opening is in sorted order, and busy has every part of the
// story away from where it began, with a secret revealed twice.
internal fun opening(): StoryState =
    storyOf(listOf(npcAt("hale", 2), npcAt("finch", -1), npcAt("crow", 0)), mapOf("gold" to 0, "food" to 2, "oil" to 3))

internal fun busy(): StoryState = opening().after(
    entered("hall"), entered("attic"), entered("hall"), flagSet("lit", true), clockAdvanced("dread", 2),
    attitudeAdjusted("crow", 5), resourceAdjusted("oil", 1), secretRevealed("well"), secretRevealed("letter"),
    secretRevealed("well"),
)
