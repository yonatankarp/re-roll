package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.Refusal

/**
 * What the player's character [actor] prepares of its spellbook, as [mode] asks it: a spell to prepare as one more, to
 * keep its prepared spells or replace one of them, or a spell to prepare in place of the one it replaces. The spells on
 * offer are the decision's options, each under its spell's id.
 */
data class PrepareChoice(val actor: ActorId, val mode: Mode) : DndResume {
    /** Where the decision asking it is told apart from others: the actor and what it asks. */
    val key: String
        get() = "dnd5.5e:prepare:${actor.value}:" + when (mode) {
            Mode.Fill -> "fill"
            Mode.Change -> "change"
            is Mode.Replace -> "replace:${mode.replacing}"
        }

    /** What is asked, naming no spell: the view words the spell a replacement takes the place of. */
    val prompt: String
        get() = when (mode) {
            Mode.Fill, is Mode.Replace -> "Prepare a spell from your spellbook."
            Mode.Change -> "Change your prepared spells?"
        }

    override fun answered(answer: Option.Id): DndFrame = when (mode) {
        Mode.Fill -> DndFrame.PreparePick(actor, DndFrame.PrepareStep.Reason.Levelled, spellOf(answer.value), null)
        Mode.Change -> replaced(answer)?.let { DndFrame.PrepareReplace(actor, it) } ?: DndFrame.CarryOn
        is Mode.Replace -> DndFrame.PreparePick(actor, DndFrame.PrepareStep.Reason.LongRest, spellOf(answer.value), mode.replacing)
    }

    /** A spell to prepare as one more, whether to change what is prepared, or a spell in place of [Replace.replacing]. */
    sealed interface Mode {
        data object Fill : Mode

        data object Change : Mode

        data class Replace(val replacing: Spell.Id) : Mode
    }

    companion object {
        val KEEP = Option(Option.Id("keep"), "Keep my prepared spells")
        private const val REPLACE = "replace:"

        /** Each of [spells] offered under its id. */
        internal fun spellOptions(spells: List<Spell.Id>): List<Option> = spells.map { Option(Option.Id(it.toString()), it.toString()) }

        /** Keeping the prepared spells, then replacing each of [prepared], in the order prepared. */
        internal fun changeOptions(prepared: List<Spell.Id>): List<Option> =
            listOf(KEEP) + prepared.map { Option(Option.Id("$REPLACE$it"), "Replace $it") }

        /** The spell [answer] names, prepared or offered. */
        private fun spellOf(answer: String): Spell.Id =
            ContentId.parse(answer)?.let(Spell::Id) ?: throw Refusal("Not a spell: $answer")

        /** The spell an answer to replace names, or null for keeping the prepared spells. */
        fun replaced(answer: Option.Id): Spell.Id? = if (answer == KEEP.id) null else spellOf(answer.value.removePrefix(REPLACE))
    }
}
