package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.kernel.decision.Option

/** The player making their hero on [sheet], by one of [changes]. */
class MakeHero(val sheet: Sheet, changes: List<SheetChange>) : DndResume {
    val changes: List<SheetChange> = changes.toList()

    /** The options, one for each change, in the order given. */
    val options: List<Option> get() = changes.map { it.option }

    override fun answered(answer: Option.Id): DndFrame {
        val change = requireNotNull(changes.find { it.option.id == answer }) { "Not a change on offer: $answer" }
        return DndFrame.ChangeSheet(sheet, change)
    }

    override fun equals(other: Any?): Boolean = other is MakeHero && other.sheet == sheet && other.changes == changes

    override fun hashCode(): Int = listOf(sheet, changes).hashCode()

    override fun toString(): String = "MakeHero($sheet, $changes)"
}
