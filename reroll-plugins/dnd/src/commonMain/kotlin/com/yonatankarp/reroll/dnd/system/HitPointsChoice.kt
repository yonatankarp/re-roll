package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.system.DndFrame.BuildStep.HitPointsPick
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.Refusal

/**
 * How [actor] takes the Hit Points of the level it goes up to, having [answered] every pick of it, when the run asks
 * each time: the class's fixed value or a roll of its Hit Die.
 */
class HitPointsChoice(val actor: ActorId, answered: List<CharacterBuild.Answer>) : DndResume {
    val answered: List<CharacterBuild.Answer> = answered.toList()

    override fun answered(answer: Option.Id): DndFrame = when (answer) {
        AVERAGE -> DndFrame.BuildStep(actor, answered, HitPointsPick.Average)
        ROLL.id -> DndFrame.BuildStep(actor, answered, HitPointsPick.Roll)
        else -> throw Refusal("Not a way to take Hit Points: $answer")
    }

    override fun equals(other: Any?): Boolean = other is HitPointsChoice && other.actor == actor && other.answered == answered

    override fun hashCode(): Int = listOf(actor, answered).hashCode()

    override fun toString(): String = "HitPointsChoice(actor=$actor, answered=$answered)"

    companion object {
        val AVERAGE = Option.Id("average")
        val ROLL = Option(Option.Id("roll"), "Roll the Hit Die")

        /** The two ways offered, the fixed value's as the Hit Points it adds, Constitution counted. */
        fun options(average: Int): List<Option> = listOf(Option(AVERAGE, "Take the average ($average)"), ROLL)
    }
}
