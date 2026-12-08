package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.application.port.input.sound.Ambience
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.StoryEffect

/**
 * The sound of the place each of [scenes] stands in: the one it names, else the one its text suggests, else, for a
 * scene whose text names no place, the sound of a scene that leads to it, since talk goes on where it began. Scenes
 * are gone through in order, again and again until nothing changes, so a run of such scenes all carry the place they
 * began in; one nothing leads to from a place is quiet.
 */
internal fun placesOf(scenes: List<SceneDraft>): Map<Scene.Id, Ambience> {
    val sound = scenes.associate { it.id to (it.ambience ?: guessAmbience(it.text)) }.toMutableMap()
    val open = scenes.filter { it.ambience == null && sound[it.id] == Ambience.None }.map { it.id }.toMutableSet()
    do {
        var changed = false
        for (scene in scenes) {
            val from = sound.getValue(scene.id)
            if (from == Ambience.None) continue
            for (next in scene.choices.flatMap(::goesTo)) {
                if (open.remove(next)) {
                    sound[next] = from
                    changed = true
                }
            }
        }
    } while (changed)
    return sound
}

// The scenes a choice goes to, by any of its effects or, for a check, of its results'.
private fun goesTo(choice: ChoiceDraft): List<Scene.Id> {
    val effects = when (val act = choice.act) {
        is ChoiceDraft.Act.Effects -> act.effects
        is ChoiceDraft.Act.Check -> act.results.flatMap { it.second }
    }
    return effects.mapNotNull { effect ->
        when (effect) {
            is EffectDraft.Story -> sceneOf(effect.effect)
            is EffectDraft.System -> null
        }
    }
}

private fun sceneOf(effect: StoryEffect<Nothing>): Scene.Id? = when (effect) {
    is StoryEffect.Goto -> effect.scene
    is StoryEffect.SetFlag,
    is StoryEffect.AdvanceClock,
    is StoryEffect.AdjustAttitude,
    is StoryEffect.AdjustResource,
    is StoryEffect.StartEncounter,
    is StoryEffect.Reveal,
    is StoryEffect.System,
    -> null
}
