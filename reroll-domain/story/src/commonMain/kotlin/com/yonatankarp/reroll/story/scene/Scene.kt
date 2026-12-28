package com.yonatankarp.reroll.story.scene

import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import kotlin.jvm.JvmInline

/**
 * A place in the story, read as [text], with its [choices]; one the party may rest in ([rest]) offers the rule system's
 * rests. An empty text says nothing of the place, which is then its title and its choices alone.
 */
class Scene<out E : SystemEffect, out P : SystemPredicate, out C : Check>(
    val id: Id,
    private val text: String,
    textVariants: List<TextVariant<P>>,
    choices: List<Choice<E, P, C>>,
    val rest: Boolean = true,
) {
    internal val textVariants: List<TextVariant<P>> = textVariants.toList()
    val choices: List<Choice<E, P, C>> = choices.toList()

    /** With nothing left to choose, the story is over. A choice that is closed, or goes nowhere, still is one. */
    val isEnding: Boolean get() = choices.isEmpty()

    init {
        require(text.isEmptyOrWords()) { "Scene $id has a blank text" }
        val taken = mutableSetOf<Choice.Id>()
        for (choice in this.choices.mapNotNull { it.id }) {
            require(taken.add(choice)) { "Scene $id: duplicate choice id \"$choice\"" }
        }
    }

    /**
     * What the scene reads as where [story] stands: the first other text whose condition holds, even an empty one, else
     * its own.
     */
    fun text(story: Story, rules: Rules<*, P, *, *, *>): String =
        textVariants.find { it.condition.holds(story, rules) }?.text ?: text

    /** The slug of a scene, which can't be mistaken for the slug of anything else. */
    @JvmInline
    value class Id(private val slug: Slug) {
        override fun toString(): String = slug.toString()
    }

    /** What a scene reads as instead while [condition] holds; nothing where [text] is empty. */
    class TextVariant<out P : SystemPredicate>(val condition: Condition<P>, val text: String) {
        init {
            require(text.isEmptyOrWords()) { "A scene's other text can't be blank" }
        }
    }
}

// Spaces alone are a slip: they would be drawn as an empty line, where a text left empty on purpose is skipped.
private fun String.isEmptyOrWords(): Boolean = isEmpty() || isNotBlank()
