package com.yonatankarp.reroll.story

import com.yonatankarp.reroll.kernel.system.EncounterId

internal fun slug(text: String): Slug = requireNotNull(Slug.parse(text)) { "Not a slug: $text" }

internal fun sceneId(text: String) = SceneId(slug(text))

internal fun clockId(text: String) = ClockId(slug(text))

internal fun npcId(text: String) = NpcId(slug(text))

internal fun secretId(text: String) = SecretId(slug(text))

internal fun resourceId(text: String) = ResourceId(slug(text))

internal fun choiceId(text: String): ChoiceId = requireNotNull(ChoiceId.parse(text)) { "Not a choice id: $text" }

internal fun goto(scene: String) = StoryEffect.Goto(sceneId(scene))

internal fun advance(clock: String) = StoryEffect.AdvanceClock(clockId(clock), 1)

internal fun adjustAttitude(npc: String) = StoryEffect.AdjustAttitude(npcId(npc))

internal fun adjustResource(resource: String) = StoryEffect.AdjustResource(resourceId(resource))

internal fun start(encounter: String) = StoryEffect.StartEncounter(EncounterId(encounter))

internal fun reveal(secret: String) = StoryEffect.Reveal(secretId(secret))

internal fun effects(vararg effects: StoryEffect) = Effects(effects.toList())

internal fun visited(scene: String) = Condition.Visited(sceneId(scene), 1)

internal fun clockAt(clock: String) = Condition.Clock(clockId(clock))

internal fun attitude(npc: String) = Condition.Attitude(npcId(npc))

internal fun resourceAt(resource: String) = Condition.Resource(resourceId(resource))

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
