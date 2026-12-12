package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.story.scene.Effects
import com.yonatankarp.reroll.story.scene.FlagId
import com.yonatankarp.reroll.story.scene.ResourceId
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.Secret
import com.yonatankarp.reroll.story.scene.Slug
import com.yonatankarp.reroll.story.scene.StoryEffect

// What an adventure of the application's tests says happens, by the slugs the adventure writes.

internal fun slug(text: String) = requireNotNull(Slug.parse(text)) { "Not a slug: $text" }

internal fun sceneId(text: String) = Scene.Id(slug(text))

internal fun flag(text: String) = FlagId(slug(text))

internal fun setFlag(flag: String) = StoryEffect.SetFlag(flag(flag), true)

internal fun goto(scene: String) = StoryEffect.Goto(sceneId(scene))

internal fun resource(text: String) = ResourceId(slug(text))

internal fun adjust(resource: String, by: Int) = StoryEffect.AdjustResource(resource(resource), by)

internal fun reveal(secret: String) = StoryEffect.Reveal(Secret.Id(slug(secret)))

internal fun <E : SystemEffect> effects(vararg effects: StoryEffect<E>) = Effects(effects.toList())
