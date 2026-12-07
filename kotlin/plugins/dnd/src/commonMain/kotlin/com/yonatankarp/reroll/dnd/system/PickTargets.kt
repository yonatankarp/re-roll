package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option

/**
 * Which creature [actor] adds to, or takes back from, those its [spell] strikes, cast with the higher [slot] chosen or
 * else the lowest that will do: the [candidates] in reach, [count] at most, any of them several times over when the
 * spell makes [darts], and [picked] so far. Once one is picked it may be cast, though with darts only when every one is
 * aimed.
 */
class PickTargets(
    val actor: ActorId,
    val spell: Spell.Id,
    val slot: Spell.Level?,
    candidates: List<Candidate>,
    val count: Int,
    val darts: Boolean,
    picked: List<ActorId>,
) : DndResume {
    val candidates: List<Candidate> = candidates.toList()
    val picked: List<ActorId> = picked.toList()

    private val full: Boolean get() = picked.size >= count

    /**
     * Casting it, with as many as are picked; then for each candidate in turn, adding it while there is room (a dart
     * at it, or the creature itself when not yet picked), and taking one back once it is picked; then choosing
     * something else.
     */
    val options: List<Option>
        get() = buildList {
            if (picked.isNotEmpty() && (!darts || full)) {
                add(Option(CAST, "Cast ${KnownAction.Id.Cast(spell).key} (${picked.size} of $count)"))
            }
            for (candidate in candidates) {
                val times = picked.count { it == candidate.id }
                val name = candidate.id.value
                if (!full && (darts || times == 0)) {
                    val aimed = if (times > 0) ", $times aimed" else ""
                    val label = if (darts) "One at $name (${candidate.hp} HP$aimed)" else "Add $name (${candidate.hp} HP)"
                    add(Option(Option.Id("$ADD$name"), label))
                }
                if (times > 0) {
                    add(Option(Option.Id("$REMOVE$name"), if (darts) "Take one back from $name" else "Remove $name"))
                }
            }
            add(BACK)
        }

    /** Casting it at those picked, picking again with one more or one fewer (the last of it picked), or turning back. */
    override fun answered(answer: Option.Id): DndFrame {
        require(options.any { it.id == answer }) { "Not a choice of target now: $answer" }
        return when {
            answer == CAST -> DndFrame.CastAt(actor, spell, slot, picked)
            answer == BACK.id -> DndFrame.ChooseSomethingElse
            answer.value.startsWith(ADD) -> DndFrame.ChooseTargets(actor, spell, slot, picked + ActorId(answer.value.drop(1)))
            else -> {
                val last = picked.lastIndexOf(ActorId(answer.value.drop(1)))
                DndFrame.ChooseTargets(actor, spell, slot, picked.filterIndexed { index, _ -> index != last })
            }
        }
    }

    /** A creature that can be picked, with the Hit Points it has. */
    data class Candidate(val id: ActorId, val hp: Int)

    override fun equals(other: Any?): Boolean = other is PickTargets && other.actor == actor && other.spell == spell &&
        other.slot == slot && other.candidates == candidates && other.count == count && other.darts == darts &&
        other.picked == picked

    override fun hashCode(): Int = listOf(actor, spell, slot, candidates, count, darts, picked).hashCode()

    override fun toString(): String = "PickTargets(actor=$actor, spell=$spell, slot=$slot, candidates=$candidates, " +
        "count=$count, darts=$darts, picked=$picked)"

    private companion object {
        val CAST = Option.Id("cast")
        val BACK = Option(Option.Id("back"), "Choose something else")
        const val ADD = "+"
        const val REMOVE = "-"
    }
}
