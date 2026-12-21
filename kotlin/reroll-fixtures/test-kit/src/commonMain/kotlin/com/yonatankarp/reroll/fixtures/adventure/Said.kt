package com.yonatankarp.reroll.fixtures.adventure

import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.story.scene.Clock
import com.yonatankarp.reroll.story.scene.Effects
import com.yonatankarp.reroll.story.scene.FlagId
import com.yonatankarp.reroll.story.scene.Npc
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.Secret
import com.yonatankarp.reroll.story.scene.Slug
import com.yonatankarp.reroll.story.scene.StoryEffect

// What the adventures here say happens, each by the slugs the adventure writes.

internal fun slug(text: String) = requireNotNull(Slug.parse(text)) { "Not a slug: $text" }

internal fun sceneId(text: String) = Scene.Id(slug(text))

internal fun setFlag(flag: String) = StoryEffect.SetFlag(FlagId(slug(flag)), true)

internal fun goto(scene: String) = StoryEffect.Goto(sceneId(scene))

internal fun advance(clock: String, by: Int) = StoryEffect.AdvanceClock(Clock.Id(slug(clock)), by)

internal fun adjustAttitude(npc: String, by: Int) = StoryEffect.AdjustAttitude(Npc.Id(slug(npc)), by)

internal fun reveal(secret: String) = StoryEffect.Reveal(Secret.Id(slug(secret)))

internal fun startEncounter(encounter: String) = StoryEffect.StartEncounter(Encounter.Id(encounter))

internal fun gainLuck(amount: Int) = StoryEffect.System(GainLuck(amount))

internal fun <E : SystemEffect> effects(vararg effects: StoryEffect<E>) = Effects(effects.toList())
