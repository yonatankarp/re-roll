package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.Refusal

/**
 * Whether [attacker] uses one of the [features] it may use on its [hit] (at least one, each once), before the hit's
 * damage is rolled, or goes on with the hit. Nothing is spent until the hit is dealt.
 */
data class HitOffer(val attacker: ActorId, val hit: DndFrame.ApplyHit, val features: List<Feature.Id>) : DndResume {
    init {
        require(attacker == hit.attacker) { "A hit offers its features to the one that made it" }
        require(features.isNotEmpty()) { "A hit offers at least one feature" }
        require(features.distinct().size == features.size) { "A hit offers each feature once" }
        require(features.none { it in hit.riding }) { "A hit offers no feature already used on it" }
    }

    /** Each feature in turn, labelled here by its id (the view words them by name), then going on with the hit. */
    val offered: List<Offering<Answer>>
        get() = features.map { Offering(Answer.Use(it), Option(Option.Id("$USE$it"), "Use $it")) } +
            Offering(Answer.Decline, Option(DECLINE, "Go on with the hit"))

    val options: List<Option> get() = offered.map { it.option }

    override fun answered(answer: Option.Id): DndFrame =
        when (val taken = offered.find { it.option.id == answer }?.what ?: throw Refusal("Not a feature offered on the hit: $answer")) {
            is Answer.Use -> hit.copy(riding = hit.riding + taken.feature)
            Answer.Decline -> hit.copy(settled = true)
        }

    /** Using a [Use.feature] on the hit, or going on with it as it is. */
    sealed interface Answer {
        data class Use(val feature: Feature.Id) : Answer

        data object Decline : Answer
    }

    internal companion object {
        val DECLINE = Option.Id("decline")
        private const val USE = "feature:"
    }
}
