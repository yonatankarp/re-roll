package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Option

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
        val chosen = requireNotNull(changes.find { it.option.id == answer }) { "Not gear on offer: $answer" }
        return when (chosen) {
            is Change.Equip -> DndFrame.Equip(chosen.item, step)
            is Change.Stow -> DndFrame.Stow(chosen.item, step)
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

        /** Taking it from the pack and putting it on. */
        data class Equip(override val item: ContentId, override val name: String) : Change {
            override val option: Option get() = Option(Option.Id("equip:$item"), "Equip $name")
        }

        /** Putting it, from what is at hand, in the pack. */
        data class Stow(override val item: ContentId, override val name: String) : Change {
            override val option: Option get() = Option(Option.Id("stow:$item"), "Stow $name")
        }
    }

    internal companion object {
        val CARRY_ON = Option(Option.Id("done"), "Carry on")
        val DONE = Option(Option.Id("done"), "Done")
    }
}
