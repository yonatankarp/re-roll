package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * What a creature picks creatures for, one by one: its spell, a Spell Scroll's darts, or one of its features' ways of
 * being used, as Preserve Life's. It names what is picked for in the decision and its options, and says what picking
 * again and being done lead to.
 */
sealed interface Picking {
    /** How the decision's id names it. */
    val key: String

    /** How the decision's prompt and the option to be done name it. */
    val name: String

    /** [actor] picking again, with [picked] those so far. */
    fun again(actor: ActorId, picked: List<ActorId>): DndFrame

    /** [actor] done picking, at those [picked]. */
    fun done(actor: ActorId, picked: List<ActorId>): DndFrame

    /** For its [spell], cast with the higher [slot] chosen or else the lowest that will do. */
    data class OfSpell(val spell: Spell.Id, val slot: Spell.Level?) : Picking {
        override val key: String get() = KnownAction.Id.Cast(spell).key
        override val name: String get() = key

        override fun again(actor: ActorId, picked: List<ActorId>): DndFrame = DndFrame.ChooseTargets(actor, spell, slot, picked)

        override fun done(actor: ActorId, picked: List<ActorId>): DndFrame = DndFrame.CastAt(actor, spell, slot, picked)
    }

    /** For the darts of the Spell Scroll [scroll] it reads. */
    data class OfScroll(val scroll: ContentId) : Picking {
        override val key: String get() = "item:$scroll"
        override val name: String get() = key

        override fun again(actor: ActorId, picked: List<ActorId>): DndFrame = DndFrame.ChooseReadTargets(actor, scroll, picked)

        override fun done(actor: ActorId, picked: List<ActorId>): DndFrame = DndFrame.ReadAt(actor, scroll, picked)
    }

    /** For its [feature]'s way of being used at [activation], known by [name]. */
    data class OfFeature(val feature: Feature.Id, val activation: Int, override val name: String) : Picking {
        override val key: String get() = "feature:$feature:$activation"

        override fun again(actor: ActorId, picked: List<ActorId>): DndFrame =
            DndFrame.ChooseFeatureTargets(actor, feature, activation, picked)

        override fun done(actor: ActorId, picked: List<ActorId>): DndFrame =
            DndFrame.UseFeatureOn(actor, feature, activation, picked)
    }
}
