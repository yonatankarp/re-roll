package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Option

/** What the player's character puts on of what it found at [step]: one of [equippable], or nothing more. */
class GearChoice(val step: DndFrame.GearStep, equippable: List<Equippable>) : DndResume {
    val equippable: List<Equippable> = equippable.toList()

    /** One option to equip each item, in the order given, then carrying on, which comes last. */
    val options: List<Option> get() = equippable.map { it.option } + CARRY_ON

    override fun answered(answer: Option.Id): DndFrame {
        if (answer == CARRY_ON.id) return DndFrame.CarryOn
        val chosen = requireNotNull(equippable.find { it.option.id == answer }) { "Not gear on offer: $answer" }
        return DndFrame.Equip(chosen.item, step)
    }

    /** An [item] it can put on, as its [name] is shown. */
    data class Equippable(val item: ContentId, val name: String) {
        val option: Option get() = Option(Option.Id("equip:$item"), "Equip $name")
    }

    internal companion object {
        val CARRY_ON = Option(Option.Id("done"), "Carry on")
    }
}
