package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.Refusal

/**
 * Which creature [actor] adds to, or takes back from, those it picks for its spell or feature ([picking]): the
 * [candidates] in reach, [count] at most, any of them several times over when a spell makes [darts], and [picked] so
 * far. Once one is picked it may be cast, though with darts only when every one is aimed.
 */
class PickTargets(
    val actor: ActorId,
    val picking: Picking,
    candidates: List<Candidate>,
    val count: Int,
    val darts: Boolean,
    picked: List<ActorId>,
) : DndResume {
    val candidates: List<Candidate> = candidates.toList()
    val picked: List<ActorId> = picked.toList()

    private val full: Boolean get() = picked.size >= count

    /**
     * What each option does, in the order offered: casting it, with as many as are picked; then for each candidate in
     * turn, adding it while there is room (a dart at it, or the creature itself when not yet picked), and taking one
     * back once it is picked; then choosing something else.
     */
    val offered: List<Offering<Offered>> get() = choices.map { Offering(it, optionOf(it)) }

    /** An option for each of [offered], in its order. */
    val options: List<Option> get() = offered.map { it.option }

    private val choices: List<Offered>
        get() = buildList {
            if (picked.isNotEmpty() && (!darts || full)) add(Offered.Done)
            for (candidate in candidates) {
                val times = picked.count { it == candidate.id }
                if (!full && (darts || times == 0)) add(Offered.Add(candidate, times))
                if (times > 0) add(Offered.TakeBack(candidate))
            }
            add(Offered.Back)
        }

    /** Casting it at those picked, picking again with one more or one fewer (the last of it picked), or turning back. */
    override fun answered(answer: Option.Id): DndFrame =
        when (val what = offered.find { it.option.id == answer }?.what ?: throw Refusal("Not a choice of target now: $answer")) {
            Offered.Done -> picking.done(actor, picked)
            Offered.Back -> DndFrame.ChooseSomethingElse
            is Offered.Add -> picking.again(actor, picked + what.candidate.id)
            is Offered.TakeBack -> {
                val last = picked.lastIndexOf(what.candidate.id)
                picking.again(actor, picked.filterIndexed { index, _ -> index != last })
            }
        }

    /** What an option of picking does. */
    sealed interface Offered {
        /** Casting it, or using the feature, at those picked. */
        data object Done : Offered

        /** Picking [candidate], [aimed] times picked already. */
        data class Add(val candidate: Candidate, val aimed: Int) : Offered

        /** Taking back the last of [candidate] picked. */
        data class TakeBack(val candidate: Candidate) : Offered

        /** Choosing something else. */
        data object Back : Offered
    }

    /** A creature that can be picked, with the Hit Points it has. */
    data class Candidate(val id: ActorId, val hp: Int)

    override fun equals(other: Any?): Boolean = other is PickTargets && other.actor == actor &&
        other.picking == picking && other.candidates == candidates && other.count == count && other.darts == darts &&
        other.picked == picked

    override fun hashCode(): Int = listOf(actor, picking, candidates, count, darts, picked).hashCode()

    override fun toString(): String = "PickTargets(actor=$actor, picking=$picking, candidates=$candidates, " +
        "count=$count, darts=$darts, picked=$picked)"

    private fun optionOf(offered: Offered): Option = when (offered) {
        Offered.Done -> Option(CAST, "Cast ${picking.name} (${picked.size} of $count)")
        is Offered.Add -> {
            val name = offered.candidate.id.value
            val aimed = if (offered.aimed > 0) ", ${offered.aimed} aimed" else ""
            val hp = offered.candidate.hp
            Option(adding(offered.candidate.id), if (darts) "One at $name ($hp HP$aimed)" else "Add $name ($hp HP)")
        }
        is Offered.TakeBack -> {
            val name = offered.candidate.id.value
            Option(takingBack(offered.candidate.id), if (darts) "Take one back from $name" else "Remove $name")
        }
        Offered.Back -> BACK
    }

    internal companion object {
        /** The answer that casts it, or uses the feature, at those picked. */
        val CAST = Option.Id("cast")

        /** Choosing something else. */
        val BACK = Option(Option.Id("back"), "Choose something else")

        private const val ADD = "+"
        private const val REMOVE = "-"

        /** The answer that picks [target] once more. */
        fun adding(target: ActorId): Option.Id = Option.Id("$ADD${target.value}")

        /** The answer that takes back the last of [target] picked. */
        fun takingBack(target: ActorId): Option.Id = Option.Id("$REMOVE${target.value}")
    }
}
