package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.kernel.decision.Option

/** The player making their hero on [sheet], by one of [changes]. */
class MakeHero(val sheet: Sheet, changes: List<SheetChange>) : DndResume {
    val changes: List<SheetChange> = changes.toList()

    /** The options, one for each change, in the order given. */
    val options: List<Option> get() = changes.map { it.option }

    /**
     * The change offered under [answer]; else, typed, the name after "name:" when it is one a hero can have; else the
     * sheet asked again as it stands, since typed text names no other change.
     */
    override fun answered(answer: Option.Id): DndFrame {
        val change = changes.find { it.option.id == answer }
            ?: answer.value.removePrefix(SheetChange.Name.PREFIX).takeIf { it != answer.value && SheetChange.Name.TYPED.takes(it) }
                ?.let(SheetChange::Name)
            ?: SheetChange.Look(sheet.at)
        return DndFrame.ChangeSheet(sheet, change)
    }

    override fun equals(other: Any?): Boolean = other is MakeHero && other.sheet == sheet && other.changes == changes

    override fun hashCode(): Int = listOf(sheet, changes).hashCode()

    override fun toString(): String = "MakeHero($sheet, $changes)"
}
