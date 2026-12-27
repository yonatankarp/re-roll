package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.story.scene.Choice
import com.yonatankarp.reroll.story.scene.Scene

/** A scene put together but for the checks of its choices, which the scene is built with. */
internal class ScenePart<out E : SystemEffect, out P : SystemPredicate, out C : Check>(
    val id: Scene.Id,
    val text: String,
    val textVariants: List<Scene.TextVariant<P>>,
    val choices: List<ChoicePart<E, P, C>>,
    val rest: Boolean,
) {
    /** The scene, each check read by [check]; null when one of them reads as none. */
    fun <K : Check> scene(check: (C?) -> K?): Scene<E, P, K>? = Scene(
        id,
        text,
        textVariants,
        choices.map { choice ->
            when (choice) {
                is ChoicePart.Direct -> choice.choice
                is ChoicePart.Checked -> {
                    val read = check(choice.check) ?: return null
                    Choice.Check(choice.id, choice.label, choice.condition, read, choice.results)
                }
            }
        },
        rest,
    )
}
