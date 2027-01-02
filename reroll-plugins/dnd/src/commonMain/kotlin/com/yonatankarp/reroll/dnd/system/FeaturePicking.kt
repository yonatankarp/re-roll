package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.system.Refusal

// Choosing the creatures a feature works on, one by one, as Preserve Life's Bloodied friends.

/** Who [frame]'s user adds to or takes back from those its feature works on, among the creatures it reaches now. */
internal fun DndState.featureTargetsToPick(frame: DndFrame.ChooseFeatureTargets, rulebook: Rulebook): Decision<DndFrame, DndResume> {
    val user = actors.getValue(frame.actor)
    val (feature, reaches) = user.pickedFor(frame.feature, frame.activation)
    val candidates = bloodiedReached(user, reaches, rulebook).map { PickTargets.Candidate(it.id, it.hp) }
    val picking = Picking.OfFeature(frame.feature, frame.activation, feature.name)
    return pickDecision(PickTargets(frame.actor, picking, candidates, reaches.count, false, frame.picked))
}

/**
 * Whom [user] adds next to those its [feature]'s way of being used at [activation] works on, having [picked] those so
 * far; null once it has as many as it may, or no one is left to add. Of those it reaches not yet picked, the one still
 * standing with the fewest Hit Points, then the dying; the first in the Initiative order of equals.
 */
internal fun DndState.nextFeaturePick(
    user: Actor,
    feature: Feature.Id,
    activation: Int,
    picked: List<ActorId>,
    rulebook: Rulebook,
): ActorId? {
    val (_, reaches) = user.pickedFor(feature, activation)
    if (picked.size >= reaches.count) return null
    val free = bloodiedReached(user, reaches, rulebook).filter { it.id !in picked }
    return free.sortedWith(compareByDescending<Actor> { it.hp > 0 }.thenBy { it.hp }).firstOrNull()?.id
}

/**
 * [this] creature's feature [id] and whom its way of being used at [activation] reaches, chosen one by one; refused for
 * a feature it does not have at its level, as one that starts at a later level ([Feature.starts]), and for a way the
 * feature has not.
 */
private fun Actor.pickedFor(id: Feature.Id, activation: Int): Pair<Feature, Feature.Activation.Reach.BloodiedAllies> {
    val feature = build?.features?.find { it.id == id } ?: throw Refusal("${this.id.value} has no $id")
    val way = feature.activations.getOrNull(activation) ?: throw Refusal("$id has no way of being used at $activation")
    return when (val reaches = way.reaches) {
        is Feature.Activation.Reach.BloodiedAllies -> feature to reaches
        Feature.Activation.Reach.Itself, is Feature.Activation.Reach.Ally, is Feature.Activation.Reach.Foe ->
            error("$id works on one creature")
    }
}
