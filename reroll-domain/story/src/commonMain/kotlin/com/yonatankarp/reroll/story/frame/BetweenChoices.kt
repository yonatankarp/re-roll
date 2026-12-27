package com.yonatankarp.reroll.story.frame

import com.yonatankarp.reroll.kernel.system.RestOption
import com.yonatankarp.reroll.kernel.system.SceneAction
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.story.scene.Rules
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.state.StoryState

// What the rule system offers between a scene's choices: its rests and its actions.

/**
 * The rests the rule system offers in [scene] where [story] stands: none where the scene leaves no time to rest, and
 * one rest a visit, so resting again and again passes no time for free.
 */
internal fun <E : SystemEffect> Rules<E, *, *, *, *>.restsIn(scene: Scene<*, *, *>, story: StoryState): List<RestOption<E>> =
    if (!scene.rest || story.restedIn == story.visit) emptyList() else rests()

/** What the rule system lets the player do in [scene] between its choices: what takes a rest's time only where it leaves time to rest. */
internal fun <E : SystemEffect> Rules<E, *, *, *, *>.actionsIn(scene: Scene<*, *, *>): List<SceneAction<E>> =
    sceneActions().filter { !it.needsRest || scene.rest }
