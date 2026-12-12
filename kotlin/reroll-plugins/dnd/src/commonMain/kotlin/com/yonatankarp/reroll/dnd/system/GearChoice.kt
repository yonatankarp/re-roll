package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.Refusal

/** What the player's character changes of its gear at [step]: one of [changes], or nothing more. */
class GearChoice(val step: DndFrame.ChoosingGear, changes: List<Change>) : DndResume {
    val changes: List<Change> = changes.toList()

    /** One option for each change, in the order given, then being done, which comes last. */
    val options: List<Option> get() = changes.map { it.option } + done

    /** Being done: carrying on after a find, done with the gear at rest. */
    private val done: Option
        get() = when (step) {
            is DndFrame.GearStep -> CARRY_ON
            is DndFrame.GearAtRest -> DONE
        }

    override fun answered(answer: Option.Id): DndFrame {
        if (answer == done.id) return DndFrame.CarryOn
        val chosen = changes.find { it.option.id == answer } ?: throw Refusal("Not gear on offer: $answer")
        return when (chosen) {
            is Change.Equip -> DndFrame.Equip(chosen.item, step)
            is Change.Stow -> DndFrame.Stow(chosen.item, step)
            is Change.Attune -> DndFrame.Attune(chosen.item, step)
            is Change.Unattune -> DndFrame.Unattune(chosen.item, step)
        }
    }

    override fun equals(other: Any?): Boolean = other is GearChoice && other.step == step && other.changes == changes

    override fun hashCode(): Int = listOf(step, changes).hashCode()

    override fun toString(): String = "GearChoice(step=$step, changes=$changes)"

    /** A change to the gear of an [item], as its [name] is shown. */
    sealed interface Change {
        val item: ContentId
        val name: String
        val option: Option

        /** Whether it takes the time of a rest, as attuning to a magic item or ending that does. */
        val takesARest: Boolean

        /** Taking it from the pack and putting it on. */
        data class Equip(override val item: ContentId, override val name: String) : Change {
            override val option: Option get() = Option(equipping(item), "Equip $name")
            override val takesARest: Boolean get() = false
        }

        /** Putting it, from what is at hand, in the pack. */
        data class Stow(override val item: ContentId, override val name: String) : Change {
            override val option: Option get() = Option(stowing(item), "Stow $name")
            override val takesARest: Boolean get() = false
        }

        /** Attuning to the magic item, so its magic works for the character. */
        data class Attune(override val item: ContentId, override val name: String) : Change {
            override val option: Option get() = Option(attuning(item), "Attune to $name")
            override val takesARest: Boolean get() = true
        }

        /** Ending the character's attunement to the magic item. */
        data class Unattune(override val item: ContentId, override val name: String) : Change {
            override val option: Option get() = Option(unattuning(item), "End attunement to $name")
            override val takesARest: Boolean get() = true
        }
    }

    companion object {
        internal val CARRY_ON = Option(Option.Id("done"), "Carry on")
        internal val DONE = Option(Option.Id("done"), "Done")

        /** The answer that puts [item] on, from the pack. */
        fun equipping(item: ContentId): Option.Id = Option.Id("equip:$item")

        /** The answer that puts [item] in the pack. */
        fun stowing(item: ContentId): Option.Id = Option.Id("stow:$item")

        /** The answer that attunes the character to [item]. */
        fun attuning(item: ContentId): Option.Id = Option.Id("attune:$item")

        /** The answer that ends the character's attunement to [item]. */
        fun unattuning(item: ContentId): Option.Id = Option.Id("unattune:$item")
    }
}
